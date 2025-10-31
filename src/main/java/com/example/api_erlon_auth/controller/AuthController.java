package com.example.api_erlon_auth.controller;

import com.example.api_erlon_auth.dto.LoginRequest;
import com.example.api_erlon_auth.dto.RecoverPasswordRequest;
import com.example.api_erlon_auth.dto.SignupRequest;
import com.example.api_erlon_auth.model.User;
import com.example.api_erlon_auth.service.AuthService;
import com.example.api_erlon_auth.service.RateLimitService;
import com.example.api_erlon_auth.service.SymmetricCryptoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService service;
    private final SymmetricCryptoService cryptoService;
    private final RateLimitService rateLimitService;

    public AuthController(AuthService service,
                          SymmetricCryptoService cryptoService,
                          RateLimitService rateLimitService) {
        this.service = service;
        this.cryptoService = cryptoService;
        this.rateLimitService = rateLimitService;
    }


    @PostMapping("/signup")
    public ResponseEntity<String> signup(@RequestBody SignupRequest req) {
        try {
            String token = service.signup(req);
            String encryptedToken = cryptoService.encrypt(token);
            return ResponseEntity.ok(encryptedToken);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro: " + e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest req) {
        try {
            String token = service.login(req);
            String encryptedToken = cryptoService.encrypt(token);
            return ResponseEntity.ok(encryptedToken);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Erro: " + e.getMessage());
        }
    }

    @PostMapping("/recuperar-senha")
    public ResponseEntity<String> recover(@RequestBody RecoverPasswordRequest req) {
        try {
            String token = service.recoverPassword(req);
            String encryptedToken = cryptoService.encrypt(token);
            return ResponseEntity.ok(encryptedToken);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro: " + e.getMessage());
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(@RequestHeader("Authorization") String authHeader) {
        try {
            String encryptedToken = authHeader.replace("SDWork ", "");

            String token = cryptoService.decrypt(encryptedToken);

            service.logout(token);
            return ResponseEntity.ok("Logout realizado.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro: " + e.getMessage());
        }
    }

    @GetMapping("/eu")
    public ResponseEntity<?> getUser(@RequestParam(value = "token", required = false) String encryptedToken,
                                     HttpServletRequest request) {
        try {
            if (encryptedToken == null || encryptedToken.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Token ausente");
            }

            String token = cryptoService.decrypt(encryptedToken);

            String clientIp = request.getRemoteAddr();
            String limitKey = clientIp + ":" + token.hashCode();
            if (!rateLimitService.isAllowed(limitKey)) {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                        .body("Muitas requisições. Tente novamente em 1 minuto.");
            }

            User user = service.getUserByToken(token);
            return ResponseEntity.ok(user);

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro interno: " + e.getMessage());
        }
    }
}
