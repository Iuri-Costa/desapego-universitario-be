package com.marketplace.desapegoUniversitario;

import com.jayway.jsonpath.JsonPath;
import com.marketplace.desapegoUniversitario.exception.TokenInvalidoException;
import com.marketplace.desapegoUniversitario.service.GoogleIdTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginGoogleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GoogleIdTokenService googleIdTokenService;

    private String login(String idToken) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"%s\"}".formatted(idToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void deveCriarContaInstitucionalEAutenticarPeloGoogle() throws Exception {
        String email = TestAutenticacao.novoEmail();
        when(googleIdTokenService.verificar("google-token"))
                .thenReturn(new GoogleIdTokenService.PerfilGoogle(email, "Aluno Google"));

        String tokens = login("google-token");
        String accessToken = JsonPath.read(tokens, "$.accessToken");

        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void contaCadastradaDeveSerAprovadaPeloGoogleSemTrocarSenha() throws Exception {
        String email = TestAutenticacao.novoEmail();
        TestAutenticacao.cadastrar(mockMvc, email);
        when(googleIdTokenService.verificar("google-token"))
                .thenReturn(new GoogleIdTokenService.PerfilGoogle(email, "Aluno Google"));

        login("google-token");

        mockMvc.perform(post("/api/v1/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"senha\":\"%s\"}"
                                .formatted(email, TestAutenticacao.SENHA)))
                .andExpect(status().isOk());
    }

    @Test
    void dominioNaoInstitucionalDeveSerRecusado() throws Exception {
        when(googleIdTokenService.verificar("google-token"))
                .thenReturn(new GoogleIdTokenService.PerfilGoogle("aluno@gmail.com", "Aluno Google"));

        mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"google-token\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DOMINIO_INVALIDO"));
    }

    @Test
    void tokenGoogleInvalidoDeveRetornar401() throws Exception {
        when(googleIdTokenService.verificar("google-token"))
                .thenThrow(new TokenInvalidoException("Token do Google inválido"));

        mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"google-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("TOKEN_INVALIDO"));
    }

    @Test
    void idTokenEmBrancoDeveSerRejeitado() throws Exception {
        mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"));
    }
}
