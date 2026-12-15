package com.example.gestionclinica.backend.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class ImportAccounts implements ApplicationRunner {
    private final ChatStore store;
    private final ObjectMapper mapper;
    private final String source;
    public ImportAccounts(ChatStore store,ObjectMapper mapper,@Value("${chat.accounts-file:}") String source) {
        this.store=store;this.mapper=mapper;this.source=source;
    }
    @Override @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if(source.isBlank()) return;
        var path=Path.of(source);
        if(!Files.isRegularFile(path)) throw new IllegalStateException("No se encuentra el archivo local de cuentas");
        var accounts=mapper.readTree(path.toFile());
        if(!accounts.isArray()) throw new IllegalArgumentException("Se esperaba una lista de cuentas");
        for(var a:accounts) {
            for(var field:java.util.List.of("rut","nombre","rol","passwordHash","salt"))
                if(!a.hasNonNull(field) || a.get(field).asText().isBlank()) throw new IllegalArgumentException("Cuenta incompleta");
            store.importAccount(a.get("rut").asText(),a.get("nombre").asText(),a.get("rol").asText(),
                a.path("activo").asBoolean(),a.get("passwordHash").asText(),a.get("salt").asText());
        }
    }
}
