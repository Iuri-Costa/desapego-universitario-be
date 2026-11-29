package com.marketplace.desapegoUniversitario;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.desapegoUniversitario.config.FcmConfig;
import com.marketplace.desapegoUniversitario.service.FcmNotificadorPush;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.InetSocketAddress;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FcmConfigTest {

    @Test
    void clienteFcmDeveInterromperRequisicaoQueExcedeOTimeoutDeLeitura() throws Exception {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/devagar", troca -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            troca.sendResponseHeaders(200, -1);
            troca.close();
        });
        servidor.start();
        try {
            RestClient cliente = new FcmConfig().fcmRestClient(Duration.ofMillis(100));
            String uri = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/devagar";

            long inicio = System.nanoTime();
            assertThrows(RuntimeException.class,
                    () -> cliente.get().uri(uri).retrieve().toBodilessEntity());
            long decorrido = Duration.ofNanos(System.nanoTime() - inicio).toMillis();

            assertTrue(decorrido < 800, "A requisicao demorou " + decorrido + "ms apesar do timeout de 100ms");
        } finally {
            servidor.stop(0);
        }
    }

    @Test
    void beanFcmDeveRepassarConfiguracaoDeRetry() throws Exception {
        KeyPair par = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(par.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        String credenciais = new ObjectMapper().writeValueAsString(Map.of(
                "private_key", pem,
                "client_email", "firebase@test-project.iam.gserviceaccount.com",
                "project_id", "test-project"));
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        FcmNotificadorPush notificador = new FcmConfig().fcmNotificadorPush(
                builder.build(), new ObjectMapper(), credenciais, "test-project", "escopo-teste",
                "http://localhost/oauth", "http://localhost/fcm", 2, Duration.ZERO, Duration.ZERO);

        String uriEnvio = "http://localhost/fcm/projects/test-project/messages:send";
        servidor.expect(requestTo("http://localhost/oauth"))
                .andRespond(withSuccess("{\"access_token\":\"oauth-token\",\"expires_in\":3600}",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(uriEnvio)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON).body("{\"error\":{\"code\":503}}"));
        servidor.expect(requestTo(uriEnvio))
                .andRespond(withSuccess("{\"name\":\"projects/test-project/messages/1\"}",
                        MediaType.APPLICATION_JSON));

        assertTrue(notificador.enviar("device-token", "Titulo", "Mensagem"));
        servidor.verify();
    }
}
