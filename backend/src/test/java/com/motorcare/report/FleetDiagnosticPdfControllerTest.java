package com.motorcare.report;
import com.motorcare.model.User;
import com.motorcare.repository.*;
import com.motorcare.telemetry.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class FleetDiagnosticPdfControllerTest {
 @Test void reportReturnsPdfForAnEmptyFleet(){UserRepository users=mock(UserRepository.class);MotorRepository motors=mock(MotorRepository.class);TelemetryRepository telemetry=mock(TelemetryRepository.class);MotorAlertRepository alerts=mock(MotorAlertRepository.class);MotorModelSignalRepository signals=mock(MotorModelSignalRepository.class);AnalysisRepository analyses=mock(AnalysisRepository.class);Authentication auth=mock(Authentication.class);User user=mock(User.class);when(auth.getName()).thenReturn("owner@example.com");when(users.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(user));when(user.getId()).thenReturn(3L);when(motors.findAllByOwner_IdOrderByCreatedAtDesc(3L)).thenReturn(List.of());when(analyses.findTop100ByOwner_IdOrderByCreatedAtDesc(3L)).thenReturn(List.of());MotorConditionService conditions=mock(MotorConditionService.class);when(conditions.summary(user)).thenReturn(new MotorConditionService.HealthSummary(List.of(),0,0,0,0));FleetDiagnosticPdfController controller=new FleetDiagnosticPdfController(users,motors,telemetry,alerts,signals,analyses,conditions);var response=controller.report(auth);assertEquals(200,response.getStatusCode().value());assertEquals("application/pdf",response.getHeaders().getContentType().toString());assertTrue(new String(response.getBody(),0,4).equals("%PDF"));}
}
