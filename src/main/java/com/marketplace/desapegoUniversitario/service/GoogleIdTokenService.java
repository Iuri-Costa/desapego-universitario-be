package com.marketplace.desapegoUniversitario.service;

import com.marketplace.desapegoUniversitario.exception.TokenInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Valida o ID token do Google usando o endpoint tokeninfo antes de emitir tokens próprios. */
@Service
public class GoogleIdTokenService {

    private static final Set<String> EMISSORES = Set.of("accounts.google.com", "https://accounts.google.com");

    public record PerfilGoogle(String email, String nome) {
    }

    private final RestClient restClient;
    private final List<String> clientes;

    public GoogleIdTokenService(
            RestClient.Builder construtor,
            @Value("${app.google.client-ids:}") String clientesConfigurados,
            @Value("${app.google.token-info-url:https://oauth2.googleapis.com}") String urlTokenInfo) {
        this.restClient = construtor.baseUrl(urlTokenInfo).build();
        this.clientes = Arrays.stream(clientesConfigurados.split(","))
                .map(String::trim)
                .filter(cliente -> !cliente.isEmpty())
                .toList();
    }

    public PerfilGoogle verificar(String idToken) {
        if (clientes.isEmpty()) {
            throw new TokenInvalidoException("Login com Google não está configurado neste servidor");
        }
        if (idToken == null || idToken.isBlank()) {
            throw new TokenInvalidoException("Token do Google inválido");
        }

        Map<String, Object> claims;
        try {
            claims = restClient.get()
                    .uri(uri -> uri.path("/tokeninfo").queryParam("id_token", idToken).build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
        } catch (RestClientException e) {
            throw new TokenInvalidoException("Não foi possível validar o token do Google");
        }
        if (claims == null) {
            throw new TokenInvalidoException("Não foi possível validar o token do Google");
        }

        String audiencia = Objects.toString(claims.get("aud"), "").trim();
        if (!clientes.contains(audiencia)) {
            throw new TokenInvalidoException("Token do Google não é destinado a este aplicativo");
        }
        String emissor = Objects.toString(claims.get("iss"), "").trim();
        if (!EMISSORES.contains(emissor)) {
            throw new TokenInvalidoException("Emissor do token do Google inválido");
        }
        Object exp = claims.get("exp");
        if (!(exp instanceof Number numero) || numero.longValue() <= Instant.now().getEpochSecond()) {
            throw new TokenInvalidoException("Token do Google expirado");
        }
        if (!Boolean.parseBoolean(Objects.toString(claims.get("email_verified"), "false"))) {
            throw new TokenInvalidoException("E-mail do Google não verificado");
        }
        String email = Objects.toString(claims.get("email"), "").trim();
        if (email.isBlank()) {
            throw new TokenInvalidoException("Token do Google sem e-mail");
        }
        String nome = Objects.toString(claims.get("name"), "").trim();
        if (nome.isBlank()) {
            int arroba = email.indexOf('@');
            nome = arroba > 0 ? email.substring(0, arroba) : email;
        }
        return new PerfilGoogle(email, nome);
    }
}
