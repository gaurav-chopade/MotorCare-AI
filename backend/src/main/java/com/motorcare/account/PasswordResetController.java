package com.motorcare.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/auth")
public class PasswordResetController {
    private final PasswordResetService service;
    public PasswordResetController(PasswordResetService service){this.service=service;}
    public record RequestReset(@NotBlank @Email String email){}
    public record ConfirmReset(@NotBlank String token,@NotBlank @Size(min=8,max=72) String newPassword){}
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgot(@Valid @RequestBody RequestReset request){
        service.request(request.email());
        return ResponseEntity.accepted().body(Map.of("message","If an account exists for that email, password reset instructions will be sent."));
    }
    @PostMapping("/reset-password")
    public ResponseEntity<?> reset(@Valid @RequestBody ConfirmReset request){
        if(!service.reset(request.token(),request.newPassword())) return ResponseEntity.badRequest().body(Map.of("message","Reset link is invalid, expired, or already used."));
        return ResponseEntity.ok(Map.of("message","Password reset successfully. Please sign in again."));
    }
}
