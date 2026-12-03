package com.motorcare.report;
import com.motorcare.model.User;
import com.motorcare.repository.*;
import com.motorcare.telemetry.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class FleetDiagnosticPdfMvcTest {
 @Test void authenticatedReportRouteReturnsPdfAttachment() throws Exception {
  UserRepository users=mock(UserRepository.class);MotorRepository motors=mock(MotorRepository.class);TelemetryRepository telemetry=mock(TelemetryRepository.class);MotorAlertRepository alerts=mock(MotorAlertRepository.class);MotorModelSignalRepository signals=mock(MotorModelSignalRepository.class);AnalysisRepository analyses=mock(AnalysisRepository.class);User user=mock(User.class);
  when(users.findByEmailIgnoreCase("owner@example.com")).thenReturn(Optional.of(user));when(user.getId()).thenReturn(1L);when(motors.findAllByOwner_IdOrderByCreatedAtDesc(1L)).thenReturn(List.of());when(analyses.findTop100ByOwner_IdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
  MotorConditionService conditions=mock(MotorConditionService.class);when(conditions.summary(user)).thenReturn(new MotorConditionService.HealthSummary(List.of(),0,0,0,0));
  MockMvc mvc=MockMvcBuilders.standaloneSetup(new FleetDiagnosticPdfController(users,motors,telemetry,alerts,signals,analyses,conditions)).build();
  mvc.perform(get("/api/reports/fleet-diagnostics.pdf").principal(new UsernamePasswordAuthenticationToken("owner@example.com", "test-password")))
   .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
   .andExpect(header().string("Content-Disposition","attachment; filename=\"motorcare-fleet-diagnostics-rul.pdf\""));
 }
}
