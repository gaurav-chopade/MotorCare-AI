package com.motorcare.notification;

import com.motorcare.model.User;
import com.motorcare.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notification-preferences")
public class NotificationPreferenceController {
    private final NotificationPreferenceRepository preferences;
    private final UserRepository users;
    public NotificationPreferenceController(NotificationPreferenceRepository preferences, UserRepository users) { this.preferences = preferences; this.users = users; }
    public record PreferenceView(boolean maintenanceRemindersEnabled, boolean criticalAlertsEnabled, boolean warningAlertsEnabled) {}
    public record UpdateRequest(@NotNull Boolean maintenanceRemindersEnabled, @NotNull Boolean criticalAlertsEnabled, @NotNull Boolean warningAlertsEnabled) {}
    private User current(Authentication auth) { return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new java.util.NoSuchElementException("User not found")); }

    @GetMapping public PreferenceView get(Authentication auth) {
        return view(preferences.findByOwner_Id(current(auth).getId()).orElse(null));
    }
    @PutMapping public PreferenceView update(@Valid @RequestBody UpdateRequest request, Authentication auth) {
        User owner = current(auth);
        NotificationPreference saved = preferences.findByOwner_Id(owner.getId()).orElseGet(() -> new NotificationPreference(owner));
        saved.update(request.maintenanceRemindersEnabled(), request.criticalAlertsEnabled(), request.warningAlertsEnabled());
        return view(preferences.save(saved));
    }
    private static PreferenceView view(NotificationPreference p) {
        return p == null ? new PreferenceView(true, true, true) : new PreferenceView(p.isMaintenanceRemindersEnabled(), p.isCriticalAlertsEnabled(), p.isWarningAlertsEnabled());
    }
}
