package com.example.gestionclinica.backend;

import com.example.gestionclinica.backend.chat.*;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.*;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired ChatStore store;
    @Autowired JdbcTemplate db;
    long ana,juan,tercero;
    @BeforeEach void seed() {
        db.update("DELETE FROM chat_messages"); db.update("DELETE FROM chat_accounts");
        for (String rut:java.util.List.of("test-a","test-b","test-c")) {
            String salt="AAAAAAAAAAAAAAAAAAAAAA==";
            store.importAccount(rut,rut,"FUNCIONARIO",true,ChatAuth.hash("Prueba123!",salt),salt);
        }
        ana=store.byRut("test-a").id(); juan=store.byRut("test-b").id(); tercero=store.byRut("test-c").id();
    }
    @Test void loginPrincipalValidaLaCuentaSinExponerSecretos() {
        var body = Map.of("rut","test-c","password","Prueba123!");
        var path = "/auth/login";
        var result = http.postForObject(path,body,JsonNode.class);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.path("rut").asText()).isEqualTo("TEST-C");
        assertThat(result.path("rol").asText()).isEqualTo("FUNCIONARIO");
        for (var clave : java.util.List.of("", "incorrecta")) {
            assertThat(http.postForEntity(path,Map.of("rut","test-c","password",clave),String.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
        db.update("UPDATE chat_accounts SET activo=FALSE WHERE rut='TEST-C'");
        assertThat(http.postForEntity(path,body,String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    String login(String rut) {
        return http.postForObject("/chat/session", Map.of("rut",rut,"password","Prueba123!"), JsonNode.class).get("token").asText();
    }
    ResponseEntity<JsonNode> request(HttpMethod method,String path,String token,Object body) {
        var headers=new HttpHeaders(); if(token!=null) headers.setBearerAuth(token);
        return http.exchange(path,method,new HttpEntity<>(body,headers),JsonNode.class);
    }
    @Test void exigeCredencialesYNoExponeHashesEnContactos() {
        assertThat(request(HttpMethod.GET,"/chat/contacts",null,null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.postForEntity("/chat/session",Map.of("rut","test-a","password","incorrecta"),String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        var contacts=request(HttpMethod.GET,"/chat/contacts",login("test-a"),null);
        assertThat(contacts.getBody().size()).isEqualTo(2);
        assertThat(contacts.getBody().toString()).doesNotContain("salt","password","rut");
    }
    @Test void dosCuentasIntercambianMensajesSinDuplicarlos() {
        String a=login("test-a"),b=login("test-b");
        var body=Map.of("clientId",UUID.randomUUID().toString(),"texto","Hola, ¿puedes responder?");
        var sent=request(HttpMethod.POST,"/chat/contacts/"+juan+"/messages",a,body);
        assertThat(sent.getStatusCode()).isEqualTo(HttpStatus.OK);
        long id=sent.getBody().get("id").asLong();
        var repeated=request(HttpMethod.POST,"/chat/contacts/"+juan+"/messages",a,body);
        assertThat(repeated.getBody().get("id").asLong()).isEqualTo(id);
        var received=request(HttpMethod.GET,"/chat/contacts/"+ana+"/messages",b,null);
        assertThat(received.getBody().size()).isEqualTo(1);
        assertThat(received.getBody().get(0).get("senderId").asLong()).isEqualTo(ana);
        request(HttpMethod.POST,"/chat/contacts/"+ana+"/messages",b,
            Map.of("clientId",UUID.randomUUID().toString(),"texto","Sí, recibido"));
        assertThat(request(HttpMethod.GET,"/chat/contacts/"+juan+"/messages?after="+id,a,null).getBody().size()).isEqualTo(1);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM chat_messages",Integer.class)).isEqualTo(2);
    }
    @Test void terceraCuentaNoPuedeLeerConversacionAjenaNiReasignarEnvio() {
        String a=login("test-a");
        var body=Map.of("clientId",UUID.randomUUID().toString(),"texto","Privado");
        request(HttpMethod.POST,"/chat/contacts/"+juan+"/messages",a,body);
        assertThat(request(HttpMethod.GET,"/chat/contacts/"+ana+"/messages",login("test-c"),null).getBody().size()).isZero();
        assertThat(request(HttpMethod.POST,"/chat/contacts/"+tercero+"/messages",a,body).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
    @Test void validaMensajesYDestinatarios() {
        String a=login("test-a");
        for(String text:java.util.List.of("  ","x".repeat(2001))) {
            assertThat(request(HttpMethod.POST,"/chat/contacts/"+juan+"/messages",a,
                Map.of("clientId",UUID.randomUUID().toString(),"texto",text)).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        assertThat(request(HttpMethod.GET,"/chat/contacts/"+ana+"/messages",a,null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(request(HttpMethod.GET,"/chat/contacts/"+juan+"/messages?after=-1",a,null).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void cerrarSesionYDesactivarCuentaRevocanAcceso() {
        String a=login("test-a");
        request(HttpMethod.DELETE,"/chat/session",a,null);
        assertThat(request(HttpMethod.GET,"/chat/contacts",a,null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        a=login("test-a");
        db.update("UPDATE chat_accounts SET activo=FALSE WHERE id=?",ana);
        assertThat(request(HttpMethod.GET,"/chat/contacts",a,null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
