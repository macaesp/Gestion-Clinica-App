package com.example.gestionclinica.backend;

import com.example.gestionclinica.backend.model.Funcionario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FuncionariosIntegrationTest {
    @Autowired private TestRestTemplate http;

    @Test void devuelveElContratoConsumidoPorAndroid() {
        var respuesta = http.getForEntity("/funcionarios", Funcionario[].class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getHeaders().getContentType()).isNotNull();
        assertThat(respuesta.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        assertThat(respuesta.getBody()).hasSize(3);
        assertThat(respuesta.getBody()).extracting(Funcionario::id).doesNotHaveDuplicates();
        for (var funcionario : respuesta.getBody()) {
            assertThat(funcionario.id()).isPositive();
            assertThat(funcionario.rut()).isNotBlank();
            assertThat(funcionario.nombre()).isNotBlank();
            assertThat(funcionario.centroSalud()).isNotBlank();
            assertThat(funcionario.cargo()).isNotBlank();
            assertThat(funcionario.estado()).isNotBlank();
        }
        assertThat(respuesta.getBody()[0].nombre()).isEqualTo("María González (prueba)");
    }

    @Test void rechazaEscriturasPorqueElDirectorioEsSoloLectura() {
        var respuesta = http.postForEntity("/funcionarios", null, String.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test void rutaInexistenteDevuelve404() {
        assertThat(http.getForEntity("/no-existe", String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
