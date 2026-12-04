package com.projeto.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.entity.ConviteAcesso;
import com.projeto.repository.ConviteAcessoRepository;

@Service
public class ConviteTentativa {

	static final int LIMITE = 5;

	private final ConviteAcessoRepository repositorio;

	public ConviteTentativa(ConviteAcessoRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public int somar(Long id) {
		ConviteAcesso convite = repositorio.findById(id).orElse(null);
		if (convite == null) {
			return LIMITE;
		}
		int total = convite.getTentativas() + 1;
		if (total >= LIMITE) {
			repositorio.delete(convite);
			return total;
		}
		convite.setTentativas(total);
		return total;
	}
}
