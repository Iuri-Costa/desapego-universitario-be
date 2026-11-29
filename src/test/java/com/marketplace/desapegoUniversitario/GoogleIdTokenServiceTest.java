package com.marketplace.desapegoUniversitario;

import com.marketplace.desapegoUniversitario.exception.TokenInvalidoException;
import com.marketplace.desapegoUniversitario.service.GoogleIdTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GoogleIdTokenServiceTest {

    private static final long EXP_FUTURO = System.currentTimeMillis() / 1000 + 600;

    private MockRestServiceServer servidor;
    private GoogleIdTokenService servico;

    @BeforeEach
    void configurar() {
        RestClient.Builder construtor = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(construtor).build();
        servico = new GoogleIdTokenService(construtor, "cliente-web, cliente-android", "https://google.test");
    }

    private void responder(String json) {
        servidor.expect(requestTo("https://google.test/tokeninfo?id_token=token-google"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private static String claims(String overrides) {
        return """
                {"aud":"cliente-web","iss":"https://accounts.google.com","exp":%d,
                 "email_verified":true,"email":"aluno@unifor.br","name":"Aluno Teste"%s}
                """.formatted(EXP_FUTURO, overrides);
    }

    @Test
    void tokenValidoDeveDevolverEmailENome() {
        responder(claims(""));

        GoogleIdTokenService.PerfilGoogle perfil = servico.verificar("token-google");

        assertEquals("aluno@unifor.br", perfil.email());
        assertEquals("Aluno Teste", perfil.nome());
        servidor.verify();
    }

    @Test
    void nomeDeveVirDoEmailQuandoGoogleNaoInforma() {
        responder(claims("").replace(",\"name\":\"Aluno Teste\"", ""));

        assertEquals("aluno", servico.verificar("token-google").nome());
    }

    @Test
    void audienciaDiferenteDeveSerRejeitada() {
        responder(claims("").replace("cliente-web", "outro-cliente"));

        assertThrows(TokenInvalidoException.class, () -> servico.verificar("token-google"));
    }

    @Test
    void emissorDesconhecidoDeveSerRejeitado() {
        responder(claims("").replace("https://accounts.google.com", "https://evil.test"));

        assertThrows(TokenInvalidoException.class, () -> servico.verificar("token-google"));
    }

    @Test
    void tokenExpiradoDeveSerRejeitado() {
        responder(claims("").replace("\"exp\":" + EXP_FUTURO, "\"exp\":1"));

        assertThrows(TokenInvalidoException.class, () -> servico.verificar("token-google"));
    }

    @Test
    void emailNaoVerificadoDeveSerRejeitado() {
        responder(claims("").replace("true", "false"));

        assertThrows(TokenInvalidoException.class, () -> servico.verificar("token-google"));
    }

    @Test
    void respostaDeErroDoGoogleDeveViralirExcecao() {
        servidor.expect(requestTo("https://google.test/tokeninfo?id_token=token-google"))
                .andRespond(withBadRequest());

        assertThrows(TokenInvalidoException.class, () -> servico.verificar("token-google"));
    }

    @Test
    void semClientesConfiguradosDeveFalharSemChamarGoogle() {
        RestClient.Builder construtor = RestClient.builder();
        GoogleIdTokenService semConfig = new GoogleIdTokenService(construtor, "", "https://google.test");

        assertThrows(TokenInvalidoException.class, () -> semConfig.verificar("token-google"));
        assertThrows(TokenInvalidoException.class, () -> servico.verificar(null));
    }
}
