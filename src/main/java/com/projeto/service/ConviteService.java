package com.projeto.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.dto.UsuarioDTO;
import com.projeto.entity.ConviteAcesso;
import com.projeto.entity.Usuario;
import com.projeto.repository.ConviteAcessoRepository;
import com.projeto.repository.UsuarioRepository;
import com.projeto.util.Emails;
import com.projeto.util.exception.RegraDeNegocioException;

@Service
public class ConviteService {

	private static final Logger log = LoggerFactory.getLogger(ConviteService.class);
	private static final SecureRandom ALEATORIO = new SecureRandom();

	private final UsuarioRepository usuarioRepository;
	private final ConviteAcessoRepository convites;
	private final PasswordEncoder passwordEncoder;
	private final EnvioEmail email;
	private final ConviteTentativa tentativas;

	public ConviteService(
			UsuarioRepository usuarioRepository,
			ConviteAcessoRepository convites,
			PasswordEncoder passwordEncoder,
			EnvioEmail email,
			ConviteTentativa tentativas) {
		this.usuarioRepository = usuarioRepository;
		this.convites = convites;
		this.passwordEncoder = passwordEncoder;
		this.email = email;
		this.tentativas = tentativas;
	}

	public String senhaProvisoria() {
		byte[] bytes = new byte[24];
		ALEATORIO.nextBytes(bytes);
		return Base64.getEncoder().encodeToString(bytes);
	}

	@Transactional
	public void abrir(Usuario usuario) {
		usuario.setConvitePendente(true);
		usuario.setTokenAcesso(null);
		usuario.setSenhaHash(passwordEncoder.encode(senhaProvisoria()));
		Usuario salvo = usuarioRepository.save(usuario);
		try {
			gravarEEnviar(salvo);
		} catch (RegraDeNegocioException ex) {
			log.warn("Convite da conta {} ficou pendente: {}", salvo.getId(), ex.getMessage());
		}
	}

	@Transactional
	public void reenviar(Usuario usuario) {
		if (!usuario.isConvitePendente()) {
			throw new RegraDeNegocioException("Esta conta já confirmou o e-mail.");
		}
		ConviteAcesso atual = convites.findByUsuarioId(usuario.getId()).orElse(null);
		if (atual != null && atual.getCriadoEm().isAfter(Instant.now().minus(1, ChronoUnit.MINUTES))) {
			throw new RegraDeNegocioException("Aguarde um minuto para reenviar o código.");
		}
		gravarEEnviar(usuario);
	}

	@Transactional
	public void reenviarPublico(String emailInformado) {
		Optional<Usuario> encontrado = usuarioRepository.findByEmailIgnoreCase(Emails.normalizar(emailInformado));
		if (encontrado.isEmpty() || !encontrado.get().isConvitePendente()) {
			return;
		}
		Usuario usuario = encontrado.get();
		ConviteAcesso atual = convites.findByUsuarioId(usuario.getId()).orElse(null);
		if (atual != null && atual.getCriadoEm().isAfter(Instant.now().minus(1, ChronoUnit.MINUTES))) {
			return;
		}
		gravarEEnviar(usuario);
	}

	@Transactional
	public UsuarioDTO.Sessao confirmar(String emailInformado, String codigo, String senha) {
		Usuario usuario = usuarioRepository.findByEmailIgnoreCase(Emails.normalizar(emailInformado)).orElse(null);
		ConviteAcesso convite = usuario == null ? null : convites.findByUsuarioId(usuario.getId()).orElse(null);
		if (usuario == null || !usuario.isConvitePendente() || convite == null || !convite.getExpiraEm().isAfter(Instant.now())) {
			throw new RegraDeNegocioException("Código inválido ou expirado.");
		}
		if (!passwordEncoder.matches(codigo, convite.getCodigoHash())) {
			int total = tentativas.somar(convite.getId());
			if (total >= ConviteTentativa.LIMITE) {
				throw new RegraDeNegocioException("Peça um novo código.");
			}
			throw new RegraDeNegocioException("Código inválido ou expirado.");
		}
		usuario.setSenhaHash(passwordEncoder.encode(senha));
		usuario.setConvitePendente(false);
		usuario.setTokenAcesso(UUID.randomUUID().toString());
		convites.delete(convite);
		return UsuarioDTO.Sessao.de(usuarioRepository.save(usuario));
	}

	private void gravarEEnviar(Usuario usuario) {
		String codigo = String.format("%06d", ALEATORIO.nextInt(1_000_000));
		ConviteAcesso convite = convites.findByUsuarioId(usuario.getId()).orElseGet(ConviteAcesso::new);
		convite.setUsuario(usuario);
		convite.setCodigoHash(passwordEncoder.encode(codigo));
		convite.setExpiraEm(Instant.now().plus(30, ChronoUnit.MINUTES));
		convite.setTentativas(0);
		convite.setCriadoEm(Instant.now());
		convites.save(convite);
		email.enviarCodigo(usuario.getEmail(), usuario.getNome(), codigo);
	}
}
