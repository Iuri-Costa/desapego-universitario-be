package com.marketplace.desapegoUniversitario.service;

import com.marketplace.desapegoUniversitario.domain.AcaoAuditoriaAdmin;
import com.marketplace.desapegoUniversitario.domain.AuditoriaAdmin;
import com.marketplace.desapegoUniversitario.domain.Usuario;
import com.marketplace.desapegoUniversitario.dto.AuditoriaAdminResponseDTO;
import com.marketplace.desapegoUniversitario.dto.PaginadoDTO;
import com.marketplace.desapegoUniversitario.repository.AuditoriaAdminRepository;
import com.marketplace.desapegoUniversitario.util.Paginas;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuditoriaAdminService {

    private final AuditoriaAdminRepository auditoriaRepository;

    public AuditoriaAdminService(AuditoriaAdminRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    @Transactional
    public void registrar(AcaoAuditoriaAdmin acao, Usuario ator, String alvoTipo, UUID alvoId, String detalhes) {
        auditoriaRepository.save(new AuditoriaAdmin(
                null,
                acao,
                ator,
                alvoTipo,
                alvoId,
                detalhes,
                Instant.now()
        ));
    }

    @Transactional(readOnly = true)
    public PaginadoDTO<AuditoriaAdminResponseDTO> listar(AcaoAuditoriaAdmin acao, int page, int size) {
        PageRequest paginacao = Paginas.de(page, size);
        Page<AuditoriaAdmin> pagina = acao == null
                ? auditoriaRepository.findAllByOrderByCriadoEmDesc(paginacao)
                : auditoriaRepository.findByAcaoOrderByCriadoEmDesc(acao, paginacao);
        return PaginadoDTO.de(pagina, this::paraResponse);
    }

    private AuditoriaAdminResponseDTO paraResponse(AuditoriaAdmin auditoria) {
        return new AuditoriaAdminResponseDTO(
                auditoria.getId(),
                auditoria.getAcao(),
                auditoria.getAtor() == null ? null : auditoria.getAtor().getId(),
                auditoria.getAlvoTipo(),
                auditoria.getAlvoId(),
                auditoria.getDetalhes(),
                auditoria.getCriadoEm()
        );
    }
}
