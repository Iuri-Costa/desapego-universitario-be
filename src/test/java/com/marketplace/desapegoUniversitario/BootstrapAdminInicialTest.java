package com.marketplace.desapegoUniversitario;

import com.marketplace.desapegoUniversitario.config.BootstrapAdminInicial;
import com.marketplace.desapegoUniversitario.domain.AcaoAuditoriaAdmin;
import com.marketplace.desapegoUniversitario.domain.Role;
import com.marketplace.desapegoUniversitario.domain.Usuario;
import com.marketplace.desapegoUniversitario.repository.UsuarioRepository;
import com.marketplace.desapegoUniversitario.service.AuditoriaAdminService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootstrapAdminInicialTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AuditoriaAdminService auditoriaAdminService;

    @Test
    void devePromoverContaVerificadaNoBoot() {
        Usuario usuario = usuario(Role.USUARIO, true);
        when(usuarioRepository.findByEmail("admin@universidade.edu.br")).thenReturn(Optional.of(usuario));

        new BootstrapAdminInicial(usuarioRepository, auditoriaAdminService, " ADMIN@Universidade.edu.br ").run(null);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals(Role.ADMIN, captor.getValue().getRole());
        verify(auditoriaAdminService).registrar(
                AcaoAuditoriaAdmin.PROMOCAO_ADMIN,
                null,
                "USUARIO",
                usuario.getId(),
                "Promoção automática na inicialização via ADMIN_BOOTSTRAP_EMAIL");
    }

    @Test
    void naoDevePromoverContaNaoVerificada() {
        Usuario usuario = usuario(Role.USUARIO, false);
        when(usuarioRepository.findByEmail("admin@universidade.edu.br")).thenReturn(Optional.of(usuario));

        new BootstrapAdminInicial(usuarioRepository, auditoriaAdminService, "admin@universidade.edu.br").run(null);

        verify(usuarioRepository, never()).save(any());
        verify(auditoriaAdminService, never()).registrar(any(), any(), any(), any(), any());
        assertEquals(Role.USUARIO, usuario.getRole());
    }

    @Test
    void naoDeveFazerNadaSemVariavel() {
        new BootstrapAdminInicial(usuarioRepository, auditoriaAdminService, "  ").run(null);

        verify(usuarioRepository, never()).findByEmail(any());
        verify(usuarioRepository, never()).save(any());
        verify(auditoriaAdminService, never()).registrar(any(), any(), any(), any(), any());
    }

    @Test
    void naoDeveFazerNadaQuandoEmailNaoExiste() {
        when(usuarioRepository.findByEmail(any())).thenReturn(Optional.empty());

        new BootstrapAdminInicial(usuarioRepository, auditoriaAdminService, "admin@universidade.edu.br").run(null);

        verify(usuarioRepository, never()).save(any());
        verify(auditoriaAdminService, never()).registrar(any(), any(), any(), any(), any());
    }

    private static Usuario usuario(Role role, boolean verificado) {
        return new Usuario(null, "Admin", "admin@universidade.edu.br", "hash", role, verificado, null);
    }
}
