package com.marketplace.desapegoUniversitario.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.server.WebServer;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

@ExtendWith(OutputCaptureExtension.class)
class StartupObservabilityListenerTest {

    @Test
    void deveLogarPerfilAtivoPortaEfetivaEPid(CapturedOutput output) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("dev");

        WebServer webServer = mock(WebServer.class);
        when(webServer.getPort()).thenReturn(8081);

        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class,
                withSettings().extraInterfaces(WebServerApplicationContext.class));
        when(context.getEnvironment()).thenReturn(environment);
        when(((WebServerApplicationContext) context).getWebServer()).thenReturn(webServer);

        ApplicationReadyEvent event = mock(ApplicationReadyEvent.class);
        doReturn(context).when(event).getApplicationContext();

        new StartupObservabilityListener().aoIniciar(event);

        assertThat(output.getOut() + output.getErr())
                .contains("Startup observability:")
                .contains("perfil ativo=dev")
                .contains("porta efetiva=8081")
                .contains("pid=" + ProcessHandle.current().pid());
    }

    @Test
    void deveUsarPerfisDefaultEPortaConfiguradaQuandoNaoHaWebServer(CapturedOutput output) {
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty("server.port", "8080");

        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
        when(context.getEnvironment()).thenReturn(environment);

        ApplicationReadyEvent event = mock(ApplicationReadyEvent.class);
        doReturn(context).when(event).getApplicationContext();

        new StartupObservabilityListener().aoIniciar(event);

        assertThat(output.getOut() + output.getErr())
                .contains("Startup observability:")
                .contains("perfil ativo=default")
                .contains("porta efetiva=8080")
                .contains("pid=" + ProcessHandle.current().pid());
    }
}
