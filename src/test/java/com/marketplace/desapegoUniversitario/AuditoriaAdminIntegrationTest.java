package com.marketplace.desapegoUniversitario;

import com.marketplace.desapegoUniversitario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaAdminIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void resolucaoDeDenunciaDeveGerarAuditoriaConsultavel() throws Exception {
        String dono = TestAutenticacao.cadastrarELogar(mockMvc);
        UUID anuncioId = TestAutenticacao.criarAnuncio(mockMvc, dono);
        String denunciante = TestAutenticacao.cadastrarELogar(mockMvc);
        String admin = TestAutenticacao.cadastrarAdminELogar(mockMvc, usuarioRepository);

        String corpo = mockMvc.perform(post("/api/v1/anuncios/{id}/denuncias", anuncioId)
                        .header("Authorization", "Bearer " + denunciante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"FRAUDE\",\"descricao\":\"Suspeita\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID denunciaId = UUID.fromString(com.jayway.jsonpath.JsonPath.read(corpo, "$.id"));

        mockMvc.perform(post("/api/v1/admin/denuncias/{id}/resolucao", denunciaId)
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVIDA\",\"removerAnuncio\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/auditorias")
                        .header("Authorization", "Bearer " + admin)
                        .param("acao", "RESOLUCAO_DENUNCIA")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.alvoId == '" + denunciaId
                        + "' && @.acao == 'RESOLUCAO_DENUNCIA')]").exists());
    }

    @Test
    void auditoriaDeveExigirAdmin() throws Exception {
        String usuario = TestAutenticacao.cadastrarELogar(mockMvc);

        mockMvc.perform(get("/api/v1/admin/auditorias")
                        .header("Authorization", "Bearer " + usuario))
                .andExpect(status().isForbidden());
    }
}
