package com.example.gestionclinica.backend.chat;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatAuth {
    public record LoginResult(String token,long userId,String nombre) {}
    private record Session(long userId, Instant expires) {}
    private record Attempts(int count, Instant until) {}
    private final ConcurrentHashMap<String,Session> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String,Attempts> attempts = new ConcurrentHashMap<>();
    private final ChatStore store;
    public ChatAuth(ChatStore store) { this.store=store; }

    public static String hash(String password,String salt) {
        var spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt),120000,256);
        try {
            return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded());
        } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }
    synchronized ChatStore.Account verify(String rut,String password) {
        if (rut==null || rut.isBlank() || password==null || password.isBlank() || rut.length()>32 || password.length()>256) throw denied();
        var key=rut.replace(".","").trim().toUpperCase(java.util.Locale.ROOT);
        var now=Instant.now();
        attempts.entrySet().removeIf(e->e.getValue().until().isBefore(now));
        sessions.entrySet().removeIf(e->e.getValue().expires().isBefore(now));
        var limit=attempts.get(key);
        if(limit!=null && limit.count()>=5) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        var account=store.byRut(key);
        var salt=account==null?"AAAAAAAAAAAAAAAAAAAAAA==":account.salt();
        var actual=hash(password,salt);
        if(account==null || !account.activo() || !MessageDigest.isEqual(actual.getBytes(java.nio.charset.StandardCharsets.UTF_8),account.passwordHash().getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            attempts.put(key,new Attempts(limit==null?1:limit.count()+1,now.plusSeconds(60)));
            throw denied();
        }
        attempts.remove(key);
        return account;
    }

    public LoginResult login(String rut, String password) {
        var account = verify(rut, password);
        var now = Instant.now();
        byte[] bytes=new byte[32]; new SecureRandom().nextBytes(bytes);
        var token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token,new Session(account.id(),now.plusSeconds(8*3600)));
        return new LoginResult(token,account.id(),account.nombre());
    }
    public long user(String authorization) {
        var token=token(authorization);
        var session=sessions.get(token);
        if(session==null || session.expires().isBefore(Instant.now()) || !store.active(session.userId())) {
            sessions.remove(token); throw denied();
        }
        return session.userId();
    }
    public void logout(String authorization) { sessions.remove(token(authorization)); }
    private String token(String header) {
        if(header==null || !header.startsWith("Bearer ")) throw denied();
        return header.substring(7);
    }
    private ResponseStatusException denied() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
}
