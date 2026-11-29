package com.marketplace.desapegoUniversitario.dto;

import com.marketplace.desapegoUniversitario.domain.AcaoAuditoriaAdmin;

import java.time.Instant;
import java.util.UUID;

public record AuditoriaAdminResponseDTO(
        UUID id,
        AcaoAuditoriaAdmin acao,
        UUID atorId,
        String alvoTipo,
        UUID alvoId,
        String detalhes,
        Instant criadoEm
) {
}
