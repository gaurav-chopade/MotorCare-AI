package com.motorcare.controller;
import com.motorcare.model.User; import com.motorcare.repository.UserRepository; import com.motorcare.security.JwtService; import jakarta.validation.Valid; import jakarta.validation.constraints.*; import org.springframework.http.*; import org.springframework.security.authentication.*; import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/auth") public class AuthController {
 private final UserRepository users; private final PasswordEncoder encoder; private final AuthenticationManager auth; private final JwtService jwt;
 public AuthController(UserRepository users,PasswordEncoder encoder,AuthenticationManager auth,JwtService jwt){this.users=users;this.encoder=encoder;this.auth=auth;this.jwt=jwt;}
 public record RegisterRequest(@NotBlank @Size(max=120) String name,@NotBlank @Email String email,@NotBlank @Size(min=8,max=72) String password){}
 public record LoginRequest(@NotBlank @Email String email,@NotBlank String password){}
 public record AuthResponse(String token,Long id,String name,String email,String role){}
 @PostMapping("/register") public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest r){String email=r.email().trim().toLowerCase();if(users.existsByEmailIgnoreCase(email))return ResponseEntity.status(409).body(Map.of("message","An account with this email already exists"));User u=new User();u.setName(r.name().trim());u.setEmail(email);u.setPassword(encoder.encode(r.password()));u.setRole("USER");users.save(u);return ResponseEntity.status(201).body(response(u));}
 @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest r){auth.authenticate(new UsernamePasswordAuthenticationToken(r.email().trim().toLowerCase(),r.password()));return response(users.findByEmailIgnoreCase(r.email()).orElseThrow());}

 public record ChangePasswordRequest(@NotBlank String currentPassword,@NotBlank @Size(min=8,max=72) String newPassword){}
 @PostMapping("/change-password") public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest r,org.springframework.security.core.Authentication a){User u=users.findByEmailIgnoreCase(a.getName()).orElseThrow();if(!encoder.matches(r.currentPassword(),u.getPassword()))return ResponseEntity.status(400).body(Map.of("message","Current password is incorrect"));if(encoder.matches(r.newPassword(),u.getPassword()))return ResponseEntity.badRequest().body(Map.of("message","Choose a different password"));u.setPassword(encoder.encode(r.newPassword()));users.save(u);return ResponseEntity.ok(Map.of("message","Password updated. Existing access tokens remain valid until they expire."));}
 @GetMapping("/me") public Map<String,Object> me(org.springframework.security.core.Authentication a){User u=users.findByEmailIgnoreCase(a.getName()).orElseThrow();return Map.of("id",u.getId(),"name",u.getName(),"email",u.getEmail(),"role",u.getRole());}
 private AuthResponse response(User u){return new AuthResponse(jwt.generate(u.getEmail(),u.getRole()),u.getId(),u.getName(),u.getEmail(),u.getRole());}
}
