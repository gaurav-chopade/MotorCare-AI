package com.motorcare.telemetry;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Set;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

/** In-process fan-out for telemetry persisted by the Spring application. */
@Component
public class TelemetryStreamService {
    private final ConcurrentHashMap<Long, Set<Client>> clientsByOwner = new ConcurrentHashMap<>();

    public Client subscribe(Long ownerId, long lastTelemetryId, long lastAlertId) {
        SseEmitter emitter = new SseEmitter(300_000L);
        Client client = new Client(ownerId, emitter, lastTelemetryId, lastAlertId);
        clientsByOwner.computeIfAbsent(ownerId, ignored -> ConcurrentHashMap.newKeySet()).add(client);
        Runnable cleanup = () -> remove(client);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(() -> { cleanup.run(); emitter.complete(); });
        emitter.onError(ignored -> cleanup.run());
        return client;
    }

    public void publishTelemetry(MotorTelemetry reading) {
        if (reading.getId() == null || reading.getOwnerId() == null) return;
        Set<Client> clients = clientsByOwner.get(reading.getOwnerId());
        if (clients == null) return;
        TelemetryStreamController.TelemetryEvent event = new TelemetryStreamController.TelemetryEvent(
                reading.getId(), reading.getMotorId(), reading.getTemperatureC(), reading.getVibrationMmS(),
                reading.getCurrentA(), reading.getSpeedRpm(), reading.getVoltageV(), reading.getRecordedAt(), reading.getSource());
        clients.forEach(client -> client.telemetry(event));
    }

    public void publishAlert(MotorAlert alert, String eventName) {
        if (alert.getId() == null || alert.getOwnerId() == null) return;
        Set<Client> clients = clientsByOwner.get(alert.getOwnerId());
        if (clients == null) return;
        TelemetryStreamController.AlertEvent event = new TelemetryStreamController.AlertEvent(
                alert.getId(), alert.getMotorId(), alert.getMotorCode(), alert.getSeverity(), alert.getMessage(),
                alert.getStatus(), alert.getCreatedAt());
        clients.forEach(client -> client.alert(event, eventName));
    }

    @Scheduled(fixedRate = 15_000L)
    public void keepAlive() {
        clientsByOwner.values().forEach(clients -> clients.forEach(Client::keepAlive));
    }

    private void remove(Client client) {
        Set<Client> clients = clientsByOwner.get(client.ownerId);
        if (clients != null) {
            clients.remove(client);
            if (clients.isEmpty()) clientsByOwner.remove(client.ownerId, clients);
        }
    }

    public static final class Client {
        private final Long ownerId;
        private final SseEmitter emitter;
        private long lastTelemetryId;
        private long lastAlertId;
        private boolean replaying = true;
        private final PriorityQueue<TelemetryStreamController.TelemetryEvent> pendingTelemetry =
                new PriorityQueue<>(Comparator.comparing(TelemetryStreamController.TelemetryEvent::id));
        private final List<PendingAlert> pendingAlerts = new ArrayList<>();
        private Client(Long ownerId, SseEmitter emitter, long lastTelemetryId, long lastAlertId) {
            this.ownerId = ownerId; this.emitter = emitter; this.lastTelemetryId = lastTelemetryId; this.lastAlertId = lastAlertId;
        }
        public SseEmitter emitter() { return emitter; }
        public synchronized void telemetry(TelemetryStreamController.TelemetryEvent event) {
            if (replaying) { pendingTelemetry.add(event); return; }
            sendTelemetry(event);
        }
        public synchronized void replayTelemetry(TelemetryStreamController.TelemetryEvent event) { sendTelemetry(event); }
        private void sendTelemetry(TelemetryStreamController.TelemetryEvent event) {
            if (event.id() == null || event.id() <= lastTelemetryId) return;
            try {
                emitter.send(SseEmitter.event().name("telemetry").id("t-" + event.id()).data(event));
                lastTelemetryId = event.id();
            } catch (Exception ex) { emitter.completeWithError(ex); }
        }
        public synchronized void alert(TelemetryStreamController.AlertEvent event, String eventName) {
            if (replaying) { pendingAlerts.add(new PendingAlert(event, eventName)); return; }
            sendAlert(event, eventName);
        }
        public synchronized void replayAlert(TelemetryStreamController.AlertEvent event, String eventName) { sendAlert(event, eventName); }
        private void sendAlert(TelemetryStreamController.AlertEvent event, String eventName) {
            if (event.id() == null || event.id() < lastAlertId) return;
            try {
                emitter.send(SseEmitter.event().name(eventName).id("a-" + event.id()).data(event));
                lastAlertId = Math.max(lastAlertId, event.id());
            } catch (Exception ex) { emitter.completeWithError(ex); }
        }
        public synchronized void advanceAlertCursor(long id) { lastAlertId = Math.max(lastAlertId, id); }
        public synchronized void finishReplay() {
            while (!pendingTelemetry.isEmpty()) sendTelemetry(pendingTelemetry.poll());
            pendingAlerts.sort(Comparator.comparingLong(p -> p.event().id()));
            for (PendingAlert pending : pendingAlerts) sendAlert(pending.event(), pending.name());
            pendingAlerts.clear();
            replaying = false;
        }
        private void keepAlive() {
            try { emitter.send(SseEmitter.event().comment("keepalive")); }
            catch (Exception ex) { emitter.completeWithError(ex); }
        }
        private record PendingAlert(TelemetryStreamController.AlertEvent event, String name) {}
    }
}
