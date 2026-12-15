package com.motorcare.controller;

import com.motorcare.model.Maintenance;
import com.motorcare.model.Motor;
import com.motorcare.model.User;
import com.motorcare.repository.MaintenanceRepository;
import com.motorcare.repository.MotorRepository;
import com.motorcare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MaintenanceControllerTest {
    private MaintenanceRepository tasks;
    private MotorRepository motors;
    private UserRepository users;
    private MaintenanceController controller;
    private Authentication auth;
    private User owner;
    private Motor motor;

    @BeforeEach
    void setUp() {
        tasks = mock(MaintenanceRepository.class);
        motors = mock(MotorRepository.class);
        users = mock(UserRepository.class);
        controller = new MaintenanceController(tasks, motors, users);
        auth = mock(Authentication.class);
        owner = mock(User.class);
        motor = mock(Motor.class);
        when(auth.getName()).thenReturn("owner@example.test");
        when(owner.getId()).thenReturn(7L);
        when(users.findByEmailIgnoreCase("owner@example.test")).thenReturn(Optional.of(owner));
        when(motors.findByIdAndOwner_Id(3L, 7L)).thenReturn(Optional.of(motor));
        when(tasks.save(any(Maintenance.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void createUsesAuthenticatedOwnerAndOwnedMotor() {
        var response = controller.create(new MaintenanceController.MaintenanceRequest(
                3L, "  Inspect bearings  ", "Review vibration", "HIGH", LocalDate.of(2027, 1, 15)), auth);

        assertEquals(201, response.getStatusCode().value());
        assertSame(owner, response.getBody().getOwner());
        assertSame(motor, response.getBody().getMotor());
        assertEquals("Inspect bearings", response.getBody().getTitle());
        assertEquals("HIGH", response.getBody().getPriority());
        verify(motors).findByIdAndOwner_Id(3L, 7L);
    }

    @Test
    void pagedListUsesOwnerAndValidatedFilters() {
        when(tasks.findOwnedFiltered(eq(7L), eq(3L), eq("OPEN"), eq(LocalDate.of(2027, 1, 1)),
                eq(LocalDate.of(2027, 1, 31)), eq("bearing"), any())).thenReturn(new PageImpl<>(List.of()));

        Object result = controller.all(auth, 0, 25, "dueDate", "asc", "bearing", "open", 3L,
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));

        assertInstanceOf(org.springframework.data.domain.Page.class, result);
        verify(tasks).findOwnedFiltered(eq(7L), eq(3L), eq("OPEN"), any(), any(), eq("bearing"), any());
    }

    @Test
    void cancelRejectsCompletedTask() {
        Maintenance completed = new Maintenance();
        completed.setStatus("COMPLETED");
        when(tasks.findByIdAndOwner_Id(9L, 7L)).thenReturn(Optional.of(completed));

        assertThrows(IllegalArgumentException.class, () -> controller.cancel(9L, auth));
        verify(tasks, never()).save(any());
    }
}
