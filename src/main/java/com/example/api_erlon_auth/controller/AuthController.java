package com.example.api_erlon_auth.controller;

import com.example.api_erlon_auth.dto.LoginRequest;
import com.example.api_erlon_auth.dto.RecoverPasswordRequest;
import com.example.api_erlon_auth.dto.SignupRequest;
import com.example.api_erlon_auth.model.User;
import com.example.api_erlon_auth.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/signup")
    public String signup(@RequestBody SignupRequest req) {
        try {
            return service.signup(req);
        } catch (Exception e) {
            e.printStackTrace();
            return "Erro: " + e.getMessage();
        }
    }


    @PostMapping("/login")
    public String login(@RequestBody LoginRequest req) throws Exception {
        return service.login(req);
    }

    @PostMapping("/recuperar-senha")
    public String recover(@RequestBody RecoverPasswordRequest req) throws Exception {
        return service.recoverPassword(req);
    }

    @PostMapping("/logout")
    public String logout(@RequestHeader("Authorization") String authHeader) throws Exception {
        String token = authHeader.replace("SDWork ", "");
        service.logout(token);
        return "Logout realizado.";
    }

    @GetMapping("/eu")
    public ResponseEntity<?> getUser(@RequestParam(value = "token", required = false) String token) {
        try {
            if (token == null || token.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Token ausente");
            }

            User user = service.getUserByToken(token);
            return ResponseEntity.ok(user);

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erro interno: " + e.getMessage());
        }
    }
}
