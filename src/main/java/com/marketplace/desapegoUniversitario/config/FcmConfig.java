package com.marketplace.desapegoUniversitario.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.desapegoUniversitario.service.FcmNotificadorPush;
import com.marketplace.desapegoUniversitario.service.LocalNotificadorPush;
import com.marketplace.desapegoUniversitario.service.NotificadorPush;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

@Configuration
public class FcmConfig {

    @Bean
    @Conditional(FcmCondition.class)
    public RestClient fcmRestClient(@Value("${app.fcm.read-timeout:5s}") Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(httpClient);
        fabrica.setReadTimeout(readTimeout);
        return RestClient.builder()
                .requestFactory(fabrica)
                .build();
    }

    @Bean
    @Conditional(FcmCondition.class)
    public FcmNotificadorPush fcmNotificadorPush(
            RestClient fcmRestClient,
            ObjectMapper objectMapper,
            @Value("${app.fcm.credentials}") String credenciais,
            @Value("${app.fcm.project-id:}") String projectId,
            @Value("${app.fcm.scope:https://www.googleapis.com/auth/firebase.messaging}") String scope,
            @Value("${app.fcm.oauth-url:https://oauth2.googleapis.com/token}") String oauthUrl,
            @Value("${app.fcm.send-url:https://fcm.googleapis.com/v1}") String sendUrl,
            @Value("${app.fcm.retry.max-tentativas:${FCM_RETRY_TENTATIVAS:3}}") int maxTentativas,
            @Value("${app.fcm.retry.backoff-inicial:${FCM_RETRY_BACKOFF_INICIAL:200ms}}") Duration backoffInicial,
            @Value("${app.fcm.retry.backoff-maximo:${FCM_RETRY_BACKOFF_MAXIMO:2s}}") Duration backoffMaximo) throws Exception {
        String json = credenciais.trim().startsWith("{")
                ? credenciais
                : Files.readString(Path.of(credenciais));
        // Cada tentativa usa o mesmo cliente, logo o timeout de leitura configurado acima é preservado.
        return new FcmNotificadorPush(fcmRestClient, objectMapper, json, projectId, scope, oauthUrl, sendUrl,
                maxTentativas, backoffInicial, backoffMaximo);
    }

    @Bean
    @Conditional(FcmAusenteCondition.class)
    public NotificadorPush notificadorPushLocal() {
        return new LocalNotificadorPush();
    }
}
