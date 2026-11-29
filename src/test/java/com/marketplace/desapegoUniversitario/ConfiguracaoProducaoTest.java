package com.marketplace.desapegoUniversitario;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracaoProducaoTest {

    private static final Path PROD = Path.of("src/main/resources/application-prod.properties");
    private static final Path COMPOSE = Path.of("docker-compose.yml");
    private static final Path ENV_EXEMPLO = Path.of(".env.example");

    @Test
    void apenasSegredosEssenciaisNaoDevemTerDefaultNoPerfilProd() throws IOException {
        String conteudo = Files.readString(PROD);

        for (String obrigatorio : List.of("spring.datasource.url=${JDBC_URL}",
                "spring.datasource.username=${DB_USERNAME}", "spring.datasource.password=${DB_PASSWORD}",
                "app.jwt.secret=${JWT_SECRET}")) {
            assertTrue(conteudo.contains(obrigatorio), "deve exigir: " + obrigatorio);
        }
        assertFalse(conteudo.contains("${JWT_SECRET:"));
        assertFalse(conteudo.contains("${JDBC_URL:"));
        assertFalse(conteudo.contains("${DB_USERNAME:"));
        assertFalse(conteudo.contains("${DB_PASSWORD:"));

        for (String opcional : List.of("app.mail.username=${MAIL_USERNAME:}",
                "app.mail.password=${MAIL_PASSWORD:}", "app.storage.s3.access-key=${S3_ACCESS_KEY:}",
                "app.storage.s3.secret-key=${S3_SECRET_KEY:}", "app.fcm.credentials=${FCM_CREDENTIALS:}",
                "app.fcm.project-id=${FCM_PROJECT_ID:}")) {
            assertTrue(conteudo.contains(opcional), "integração opcional sem default vazio: " + opcional);
        }
    }

    @Test
    void perfilNaoDeveTerDefaultComSegredoConhecido() throws IOException {
        String principal = Files.readString(Path.of("src/main/resources/application.properties"));
        assertFalse(principal.contains("spring.profiles.default="),
                "o perfil deve ser explícito em qualquer deploy");

        String dev = Files.readString(Path.of("src/main/resources/application-dev.properties"));
        assertTrue(dev.contains("app.jwt.secret=${JWT_SECRET}"));
        assertFalse(dev.contains("${JWT_SECRET:"), "dev não pode ter segredo JWT conhecido");
    }

    @Test
    void composeNaoDeveTrazerSenhasOuSegredosPadrao() throws IOException {
        String conteudo = Files.readString(COMPOSE);

        assertTrue(conteudo.contains("${DB_PASSWORD:?defina DB_PASSWORD no .env}"));
        assertTrue(conteudo.contains("${JWT_SECRET:?defina JWT_SECRET no .env"));
        assertTrue(conteudo.contains("${CORS_ALLOWED_ORIGINS:?defina CORS_ALLOWED_ORIGINS no .env}"));
        assertTrue(conteudo.contains("${FRONTEND_URL:?defina FRONTEND_URL no .env}"));
        assertFalse(conteudo.contains("${DB_PASSWORD:-postgres}"));
        assertFalse(conteudo.contains("${JWT_SECRET:-troque"));
        assertFalse(conteudo.contains("CORS_ALLOWED_ORIGINS:-http://localhost"));
        assertFalse(conteudo.contains("FRONTEND_URL:-http://localhost"));

        for (String opcional : List.of("MAIL_USERNAME:-", "MAIL_PASSWORD:-", "S3_ACCESS_KEY:-",
                "S3_SECRET_KEY:-", "S3_PUBLIC_BASE_URL:-", "FCM_CREDENTIALS:-", "FCM_PROJECT_ID:-")) {
            assertTrue(conteudo.contains(opcional), "variável opcional sem default vazio: " + opcional);
        }
        assertFalse(conteudo.contains("MAIL_USERNAME?"));
        assertFalse(conteudo.contains("S3_ACCESS_KEY?"));
        assertFalse(conteudo.contains("FCM_CREDENTIALS?"));
    }

    @Test
    void envExampleDeveEstarCompletoSemSegredoValido() throws IOException {
        String conteudo = Files.readString(ENV_EXEMPLO);

        for (String variavel : List.of("API_PORT", "DB_NAME", "DB_PORT", "DB_PASSWORD", "JWT_SECRET",
                "ADMIN_BOOTSTRAP_EMAIL", "MAIL_USERNAME", "MAIL_PASSWORD", "S3_ACCESS_KEY", "S3_SECRET_KEY",
                "S3_PUBLIC_BASE_URL", "FCM_CREDENTIALS", "FCM_PROJECT_ID", "OPENAPI_ENABLED",
                "SWAGGER_UI_ENABLED", "APP_VERSION", "CORS_ALLOWED_ORIGINS", "FRONTEND_URL")) {
            assertTrue(conteudo.contains(variavel + "="), "variável ausente: " + variavel);
        }
        assertFalse(conteudo.contains("JWT_SECRET=troque"));
        assertFalse(conteudo.contains("DB_PASSWORD=postgres"));
    }

    @Test
    void pipelineNaoDevePublicarImagemSemOsChecks() throws IOException {
        String ci = Files.readString(Path.of(".github/workflows/ci.yml"));
        int inicioDocker = ci.indexOf("  docker:");
        assertTrue(inicioDocker >= 0, "job docker ausente");

        String jobDocker = ci.substring(inicioDocker);
        assertTrue(jobDocker.contains("needs: [build, static-analysis, codeql]"),
                "a imagem não pode ser publicada antes de build, análise estática e CodeQL");
        assertTrue(jobDocker.contains("type=sha,format=short"),
                "a imagem deve ser rastreável pelo SHA do commit");
    }

    @Test
    void imagemNaoDeveFixarPortaNemHealthcheck() throws IOException {
        String dockerfile = Files.readString(Path.of("Dockerfile"));

        assertFalse(dockerfile.contains("ENV PORT="),
                "a imagem não pode fixar PORT: o Render injeta a porta esperada");
        assertTrue(dockerfile.contains("${PORT:-10000}"),
                "o healthcheck deve seguir a porta injetada pelo Render");
    }

    @Test
    void perfilProdDeveAssumirPortaDoRenderEBindEmTodasInterfaces() throws IOException {
        String prod = Files.readString(PROD);
        String principal = Files.readString(Path.of("src/main/resources/application.properties"));

        assertTrue(prod.contains("server.port=${PORT:10000}"),
                "o perfil prod deve usar a porta padrão do Render quando PORT não for injetada");
        assertTrue(principal.contains("server.address=${SERVER_ADDRESS:0.0.0.0}"),
                "o servidor deve escutar em todas as interfaces, como exige o Render");
    }
}
