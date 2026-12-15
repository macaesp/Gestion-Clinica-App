package com.example.gestionclinica.backend.chat;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/auth")
public class AuthController {
    public record Credentials(String rut, String password) {}
    public record Profile(String token, long userId, String nombre, String rut, String rol) {}
    public record Account(String rut, String nombre, String rol, boolean activo, String passwordHash, String salt) {}
    private final ChatAuth auth;
    private final ChatStore store;

    public AuthController(ChatAuth auth, ChatStore store) { this.auth = auth; this.store = store; }

    @PostMapping("/login")
    public Profile login(@RequestBody Credentials credentials) {
        var session = auth.login(credentials.rut(), credentials.password());
        var profile = authAccount(session.userId());
        return new Profile(session.token(), session.userId(), profile.nombre(), profile.rut(), profile.rol());
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sync(@RequestHeader(value="Authorization", required=false) String header,
                     @RequestBody Account account) {
        var owner = authAccount(auth.user(header));
        if (!(owner.rol().equals("ADMINISTRADOR_SISTEMA") || owner.rol().equals("RECURSOS_HUMANOS")))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN);
        if (account.rut() == null || account.nombre() == null || account.rol() == null ||
            account.passwordHash() == null || account.salt() == null)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST);
        store.importAccount(account.rut(), account.nombre(), account.rol(), account.activo(), account.passwordHash(), account.salt());
    }

    private ChatStore.Account authAccount(long id) { return store.byId(id); }
}
