package com.marketplace.desapegoUniversitario.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class StartupObservabilityListener {

    private static final Logger log = LoggerFactory.getLogger(StartupObservabilityListener.class);

    @EventListener(ApplicationReadyEvent.class)
    public void aoIniciar(ApplicationReadyEvent event) {
        Environment env = event.getApplicationContext().getEnvironment();
        String perfis = perfisAtivos(env);
        String porta = portaEfetiva(event, env);
        long pid = ProcessHandle.current().pid();
        log.info("Startup observability: perfil ativo={}, porta efetiva={}, pid={}", perfis, porta, pid);
    }

    private String perfisAtivos(Environment env) {
        String[] ativos = env.getActiveProfiles();
        if (ativos.length == 0) {
            ativos = env.getDefaultProfiles();
        }
        return String.join(",", ativos);
    }

    private String portaEfetiva(ApplicationReadyEvent event, Environment env) {
        if (event.getApplicationContext() instanceof WebServerApplicationContext webContext) {
            return String.valueOf(webContext.getWebServer().getPort());
        }
        return env.getProperty("local.server.port", env.getProperty("server.port", "N/A"));
    }
}
