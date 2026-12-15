package com.example.gestionclinica.backend.chat;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/chat")
public class ChatController {
    public record Login(String rut,String password) {}
    public record Send(String clientId,String texto) {}
    private final ChatAuth auth;
    private final ChatStore store;
    public ChatController(ChatAuth auth,ChatStore store) { this.auth=auth; this.store=store; }

    @PostMapping("/session")
    public ChatAuth.LoginResult login(@RequestBody Login body) { return auth.login(body.rut(),body.password()); }
    @DeleteMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value="Authorization",required=false) String header) { auth.logout(header); }
    @GetMapping("/contacts")
    public List<ChatStore.Contact> contacts(@RequestHeader(value="Authorization",required=false) String header) {
        return store.contacts(auth.user(header));
    }
    @GetMapping("/contacts/{peer}/messages")
    public List<ChatStore.Message> messages(@RequestHeader(value="Authorization",required=false) String header,
            @PathVariable long peer,@RequestParam(defaultValue="0") long after) {
        long user=auth.user(header); checkPeer(user,peer);
        if(after<0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return store.messages(user,peer,after);
    }
    @PostMapping("/contacts/{peer}/messages")
    public ChatStore.Message send(@RequestHeader(value="Authorization",required=false) String header,
            @PathVariable long peer,@RequestBody Send body) {
        long user=auth.user(header); checkPeer(user,peer);
        if(body.texto()==null || body.texto().isBlank() || body.texto().length()>2000 || body.clientId()==null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        try { if(!UUID.fromString(body.clientId()).toString().equals(body.clientId())) throw new IllegalArgumentException(); }
        catch(IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
        return store.send(user,peer,body.clientId(),body.texto().trim());
    }
    private void checkPeer(long user,long peer) {
        if(user==peer || !store.active(peer)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
