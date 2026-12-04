package com.projeto.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.entity.ConviteAcesso;

public interface ConviteAcessoRepository extends JpaRepository<ConviteAcesso, Long> {

	Optional<ConviteAcesso> findByUsuarioId(Long usuarioId);
}
