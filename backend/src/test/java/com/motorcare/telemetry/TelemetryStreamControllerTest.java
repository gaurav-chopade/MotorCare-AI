package com.motorcare.telemetry;
import com.motorcare.model.User;
import com.motorcare.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class TelemetryStreamControllerTest {
 @Test void authenticatedClientReceivesSseEmitter(){TelemetryRepository telemetry=mock(TelemetryRepository.class);UserRepository users=mock(UserRepository.class);MotorAlertRepository alerts=mock(MotorAlertRepository.class);Authentication auth=mock(Authentication.class);User user=mock(User.class);when(auth.getName()).thenReturn("owner@example.com");when(users.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(user));when(user.getId()).thenReturn(1L);when(telemetry.findByMotor_Owner_IdAndRecordedAtAfterOrderByRecordedAtDesc(anyLong(),any(),any())).thenThrow(new IllegalStateException("test stop"));TelemetryStreamController controller=new TelemetryStreamController(telemetry,users,alerts,new TelemetryStreamService());SseEmitter emitter=controller.stream(auth,-1,-1);assertNotNull(emitter);}
}
