package com.example.gestionclinica.backend.chat;

import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    public record Credentials(String rut, String password) {}
    public record Profile(String rut, String rol) {}
    private final ChatAuth auth;

    public AuthController(ChatAuth auth) { this.auth = auth; }

    @PostMapping("/auth/login")
    public Profile login(@RequestBody Credentials credentials) {
        var account = auth.verify(credentials.rut(), credentials.password());
        return new Profile(account.rut(), account.rol());
    }
}
