package dev.minechase.core.rest.controller;

import dev.minechase.core.rest.config.GoogleTokenVerifier;
import dev.minechase.core.rest.model.Account;
import dev.minechase.core.rest.model.EmailToken;
import dev.minechase.core.rest.model.dto.AccountDTO;
import dev.minechase.core.rest.model.dto.AuthDtos;
import dev.minechase.core.rest.service.AccountService;
import dev.minechase.core.rest.service.MailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccountService accountService;
    private final JwtDecoder jwtDecoder;
    private final MailService mailService;
    private final GoogleTokenVerifier googleTokenVerifier;

    @PostMapping("/reset")
    public ResponseEntity<String> register(@Valid @RequestBody AuthDtos.ResetRequest request) {
        try {
            if (this.accountService.getAccountByEmail(request.email) == null) {
                return ResponseEntity.badRequest().body("An account with that email does not exist.");
            }

            return ResponseEntity.ok("Registered successfully");
        } catch (Exception e) {
            throw new IllegalStateException("Error registering a new account: " + e.getMessage());
        }
    }

    @PostMapping("/google")
    public ResponseEntity<String> googleLogin(@RequestBody GoogleLoginRequest body) throws Exception {
        var payload = this.googleTokenVerifier.verify(body.credential());
        if (payload == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid Google token.");
        }

        String email = payload.getEmail();
        boolean emailVerified = Boolean.TRUE.equals(payload.getEmailVerified());
        String name = (String) payload.get("name");
        String picture = (String) payload.get("picture");
        String sub = (String) payload.get("sub"); // Google account id

        if (!emailVerified) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("The email is not verified by Google.");
        }

        return ResponseEntity.ok(this.accountService.googleLogin(email, name, picture, sub));
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        try {
            if (this.accountService.getAccountByEmail(request.email) != null) {
                return ResponseEntity.badRequest().body("An account with that email already exists");
            }
            if (this.accountService.getAccountByUsername(request.username) != null) {
                return ResponseEntity.badRequest().body("An account with that username already exists");
            }

            EmailToken token = this.mailService.createToken(request);

            this.mailService.sendVerificationEmail(token);

            return ResponseEntity.ok("Registered successfully, please check your email to proceed.");
        } catch (Exception e) {
            throw new IllegalStateException("Error registering a new account: " + e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return this.accountService.loginAccount(request);
    }

    @PostMapping("/me")
    public ResponseEntity<AccountDTO> me(@Valid @RequestBody AuthDtos.MeRequest request) {
        Jwt jwt;
        try {
            jwt = this.jwtDecoder.decode(request.jwt);
        } catch (BadJwtException e) {
            // Expired, malformed or signed with another key: the visitor just needs to log in again.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        System.out.println("jwt: " + jwt.toString());
        Account account = this.accountService.getAccountByEmail(jwt.getSubject());

        if (account != null) {
            AccountDTO dto = account.toDTO();
            System.out.println(dto);
            return new ResponseEntity<>(dto, HttpStatus.OK);
        }

        return ResponseEntity.notFound().build();
    }

    @GetMapping("/verify/{id}")
    public ResponseEntity<String> verify(@PathVariable String id) {
        EmailToken token = this.mailService.getTokenByToken(id);

        if (token == null) {
            return ResponseEntity.notFound().build();
        }

        this.accountService.createAccount(new Account(
                token.getUsername(),
                token.getEmail(),
                token.getPassword()
        ));
        this.mailService.deleteToken(id);

        return ResponseEntity.ok().body("Email verified successfully, you may now login.");
    }

    public record GoogleLoginRequest(String credential) {}


}
