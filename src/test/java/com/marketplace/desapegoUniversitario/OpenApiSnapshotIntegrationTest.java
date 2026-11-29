package com.marketplace.desapegoUniversitario;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiSnapshotIntegrationTest {

    private static final Path SNAPSHOT = Path.of("src/test/resources/openapi-snapshot.json");
    private static final String PROPRIEDADE_ATUALIZAR = "openapi.snapshot.update";
    private static final String COMANDO_ATUALIZAR =
            "./mvnw -Dtest=OpenApiSnapshotIntegrationTest -D" + PROPRIEDADE_ATUALIZAR + "=true test";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contratoOpenApiNaoDeveMudarSemAtualizacaoDoSnapshot() throws Exception {
        String contrato = mockMvc.perform(get("/openapi.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode contratoJson = MAPPER.readTree(contrato);
        JsonNode atual = canonico(contratoJson);

        if (Boolean.getBoolean(PROPRIEDADE_ATUALIZAR)) {
            Files.writeString(SNAPSHOT, serializar(atual), StandardCharsets.UTF_8);
            return;
        }

        assertTrue(Files.exists(SNAPSHOT),
                "Snapshot do contrato ausente em " + SNAPSHOT + ". Gere com: " + COMANDO_ATUALIZAR);

        JsonNode esperado = canonico(lerSnapshot());
        if (!esperado.equals(atual)) {
            fail("O contrato OpenAPI mudou. Se a mudança for intencional, rode: " + COMANDO_ATUALIZAR
                    + ", revise o git diff de " + SNAPSHOT + " e commite o snapshot atualizado.");
        }
    }

    private static JsonNode lerSnapshot() throws IOException {
        return MAPPER.readTree(Files.readString(SNAPSHOT, StandardCharsets.UTF_8));
    }

    private static String serializar(JsonNode contrato) throws IOException {
        return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(contrato) + System.lineSeparator();
    }

    /** Ordena recursivamente as chaves para que a ordem do springdoc não gere diffs espúrios. */
    private static JsonNode canonico(JsonNode no) {
        if (no.isObject()) {
            ObjectNode objeto = MAPPER.createObjectNode();
            List<String> campos = new ArrayList<>();
            no.fieldNames().forEachRemaining(campos::add);
            Collections.sort(campos);
            for (String campo : campos) {
                objeto.set(campo, canonico(no.get(campo)));
            }
            return objeto;
        }
        if (no.isArray()) {
            ArrayNode array = MAPPER.createArrayNode();
            no.forEach(elemento -> array.add(canonico(elemento)));
            return array;
        }
        return no.deepCopy();
    }
}
