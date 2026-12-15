package com.example.gestionclinica.backend.chat;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.util.List;

@Repository
public class ChatStore {
    public record Account(long id, String rut, String nombre, String rol, boolean activo, String passwordHash, String salt) {}
    public record Contact(long id, String nombre, String rol) {}
    public record Message(long id, long senderId, long recipientId, String clientId, String texto, String createdAt) {}
    private final JdbcTemplate db;
    public ChatStore(JdbcTemplate db) { this.db = db; }
    private static String normalize(String rut) { return rut.replace(".", "").trim().toUpperCase(java.util.Locale.ROOT); }

    public Account byRut(String rut) {
        return db.query("SELECT * FROM chat_accounts WHERE rut=?", (rs,n)->new Account(rs.getLong("id"),
            rs.getString("rut"),rs.getString("nombre"),rs.getString("rol"),rs.getBoolean("activo"),
            rs.getString("password_hash"),rs.getString("salt")), normalize(rut)).stream().findFirst().orElse(null);
    }
    public Account byId(long id) {
        return db.query("SELECT * FROM chat_accounts WHERE id=?", (rs,n)->new Account(rs.getLong("id"),
            rs.getString("rut"),rs.getString("nombre"),rs.getString("rol"),rs.getBoolean("activo"),
            rs.getString("password_hash"),rs.getString("salt")), id).stream().findFirst().orElse(null);
    }
    public boolean active(long id) {
        return Boolean.TRUE.equals(db.queryForObject("SELECT COUNT(*) > 0 FROM chat_accounts WHERE id=? AND activo=TRUE", Boolean.class, id));
    }
    public void importAccount(String rut, String nombre, String rol, boolean activo, String hash, String salt) {
        var existing = byRut(rut);
        if (existing == null) db.update("INSERT INTO chat_accounts(rut,nombre,rol,activo,password_hash,salt) VALUES(?,?,?,?,?,?)",
            normalize(rut),nombre,rol,activo,hash,salt);
        else db.update("UPDATE chat_accounts SET nombre=?,rol=?,activo=?,password_hash=?,salt=? WHERE id=?",
            nombre,rol,activo,hash,salt,existing.id());
    }
    public List<Contact> contacts(long user) {
        return db.query("SELECT id,nombre,rol FROM chat_accounts WHERE activo=TRUE AND id<>? ORDER BY nombre",
            (rs,n)->new Contact(rs.getLong(1),rs.getString(2),rs.getString(3)),user);
    }
    private final org.springframework.jdbc.core.RowMapper<Message> messageMapper = (rs,n)->new Message(
        rs.getLong("id"),rs.getLong("sender_id"),rs.getLong("recipient_id"),rs.getString("client_id"),
        rs.getString("texto"),rs.getString("created_at"));

    public List<Message> messages(long user,long peer,long after) {
        return db.query("SELECT * FROM chat_messages WHERE id>? AND ((sender_id=? AND recipient_id=?) OR (sender_id=? AND recipient_id=?)) ORDER BY id LIMIT 100",
            messageMapper,after,user,peer,peer,user);
    }
    public Message send(long user,long peer,String clientId,String texto) {
        try {
            db.update("INSERT INTO chat_messages(sender_id,recipient_id,client_id,texto,created_at) VALUES(?,?,?,?,?)",
                user,peer,clientId,texto,Instant.now().toString());
        } catch (DuplicateKeyException ignored) { /* Un reintento no crea otro mensaje. */ }
        var message = db.query("SELECT * FROM chat_messages WHERE sender_id=? AND client_id=?",messageMapper,user,clientId).getFirst();
        if (message.recipientId()!=peer || !message.texto().equals(texto))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Identificador de envío ya utilizado");
        return message;
    }
}
