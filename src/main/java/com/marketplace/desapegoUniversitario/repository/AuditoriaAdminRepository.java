package com.marketplace.desapegoUniversitario.repository;

import com.marketplace.desapegoUniversitario.domain.AcaoAuditoriaAdmin;
import com.marketplace.desapegoUniversitario.domain.AuditoriaAdmin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditoriaAdminRepository extends JpaRepository<AuditoriaAdmin, UUID> {

    Page<AuditoriaAdmin> findByAcaoOrderByCriadoEmDesc(AcaoAuditoriaAdmin acao, Pageable pageable);

    Page<AuditoriaAdmin> findAllByOrderByCriadoEmDesc(Pageable pageable);
}
