package com.projeto.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.entity.PainelAdminLimites;

public interface PainelAdminLimitesRepository extends JpaRepository<PainelAdminLimites, Long> {

	Optional<PainelAdminLimites> findByAdminId(Long adminId);
}
