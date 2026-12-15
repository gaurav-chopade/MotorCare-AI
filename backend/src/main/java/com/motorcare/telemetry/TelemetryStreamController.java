package com.motorcare.telemetry;

import com.motorcare.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryStreamController {
    private static final int REPLAY_PAGE_SIZE = 100;
    private static final int MAX_REPLAY_ROWS = 1000;
    private final TelemetryRepository telemetry;
    private final UserRepository users;
    private final MotorAlertRepository alerts;
    private final TelemetryStreamService streams;

    public TelemetryStreamController(TelemetryRepository telemetry, UserRepository users, MotorAlertRepository alerts,
            TelemetryStreamService streams) {
        this.telemetry = telemetry; this.users = users; this.alerts = alerts; this.streams = streams;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication auth, @RequestParam(defaultValue = "-1") long lastTelemetryId,
            @RequestParam(defaultValue = "-1") long lastAlertId) {
        Long ownerId = users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new NoSuchElementException("User not found")).getId();
        TelemetryStreamService.Client client = streams.subscribe(ownerId, lastTelemetryId, lastAlertId);
        try {
            replayTelemetry(client, ownerId, lastTelemetryId);
            replayAlerts(client, ownerId, lastAlertId);
        } catch (Exception ex) {
            client.emitter().completeWithError(ex);
        } finally {
            client.finishReplay();
        }
        return client.emitter();
    }

    private void replayTelemetry(TelemetryStreamService.Client client, Long ownerId, long cursor) throws Exception {
        if (cursor < 0) {
            var latest = telemetry.findByMotor_Owner_IdAndRecordedAtAfterOrderByRecordedAtDesc(
                    ownerId, LocalDateTime.now().minusMinutes(10), PageRequest.of(0, REPLAY_PAGE_SIZE));
            latest.stream().sorted(Comparator.comparing(MotorTelemetry::getId)).forEach(row -> client.replayTelemetry(event(row)));
            return;
        }
        int pages = (int) Math.ceil((double) MAX_REPLAY_ROWS / REPLAY_PAGE_SIZE);
        for (int page = 0; page < pages; page++) {
            var batch = telemetry.findByMotor_Owner_IdAndIdGreaterThanOrderByIdAsc(ownerId, cursor,
                    PageRequest.of(page, REPLAY_PAGE_SIZE));
            if (batch.isEmpty()) break;
            for (MotorTelemetry row : batch) client.replayTelemetry(event(row));
            if (batch.size() < REPLAY_PAGE_SIZE) break;
        }
    }

    private void replayAlerts(TelemetryStreamService.Client client, Long ownerId, long cursor) {
        var latest = alerts.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId);
        if (cursor < 0) {
            latest.stream().map(MotorAlert::getId).filter(java.util.Objects::nonNull).mapToLong(Long::longValue)
                    .max().ifPresent(client::advanceAlertCursor);
            return;
        }
        latest.stream().sorted(Comparator.comparing(MotorAlert::getCreatedAt)).forEach(alert -> {
            String eventName = alert.getId() > cursor ? "alert" : "alert-status";
            client.replayAlert(alertEvent(alert), eventName);
        });
    }

    private static TelemetryEvent event(MotorTelemetry row) {
        return new TelemetryEvent(row.getId(), row.getMotorId(), row.getTemperatureC(), row.getVibrationMmS(),
                row.getCurrentA(), row.getSpeedRpm(), row.getVoltageV(), row.getRecordedAt(), row.getSource());
    }
    private static AlertEvent alertEvent(MotorAlert alert) {
        return new AlertEvent(alert.getId(), alert.getMotorId(), alert.getMotorCode(), alert.getSeverity(),
                alert.getMessage(), alert.getStatus(), alert.getCreatedAt());
    }
    public record TelemetryEvent(Long id, Long motorId, Double temperatureC, Double vibrationMmS, Double currentA,
            Double speedRpm, Double voltageV, LocalDateTime recordedAt, String source) {}
    public record AlertEvent(Long id, Long motorId, String motorCode, String severity, String message,
            String status, LocalDateTime createdAt) {}
}
