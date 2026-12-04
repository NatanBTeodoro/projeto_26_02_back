package com.projeto.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.projeto.dto.UsuarioDTO;
import com.projeto.entity.ConviteAcesso;
import com.projeto.entity.Usuario;
import com.projeto.entity.enums.Perfil;
import com.projeto.repository.ConviteAcessoRepository;
import com.projeto.repository.UsuarioRepository;
import com.projeto.util.exception.RegraDeNegocioException;

@ExtendWith(MockitoExtension.class)
class ConviteServiceTest {

	@Mock
	private UsuarioRepository usuarios;
	@Mock
	private ConviteAcessoRepository convites;
	@Mock
	private EnvioEmail email;
	@Mock
	private ConviteTentativa tentativas;

	private PasswordEncoder encoder;
	private Usuario usuario;
	private ConviteService service;

	@BeforeEach
	void preparar() {
		encoder = new BCryptPasswordEncoder(4);
		usuario = new Usuario();
		usuario.setId(4L);
		usuario.setNome("Ana");
		usuario.setEmail("ana@casa.com");
		usuario.setPerfil(Perfil.USUARIO);
		usuario.setConvitePendente(true);
		service = new ConviteService(usuarios, convites, encoder, email, tentativas);
	}

	@Test
	void codigoCertoGravaASenhaEscolhidaEAbreASessao() {
		ConviteAcesso convite = convite("123456");
		when(usuarios.findByEmailIgnoreCase("ana@casa.com")).thenReturn(Optional.of(usuario));
		when(convites.findByUsuarioId(4L)).thenReturn(Optional.of(convite));
		when(usuarios.save(usuario)).thenReturn(usuario);

		UsuarioDTO.Sessao sessao = service.confirmar("ana@casa.com", "123456", "Senha123!");

		assertFalse(usuario.isConvitePendente());
		assertTrue(encoder.matches("Senha123!", usuario.getSenhaHash()));
		assertNotNull(sessao.token());
		verify(convites).delete(convite);
		verify(email, never()).enviarCodigo(any(), any(), any());
	}

	@Test
	void codigoErradoPedeNovoCodigoDepoisDoLimite() {
		ConviteAcesso convite = convite("123456");
		when(usuarios.findByEmailIgnoreCase("ana@casa.com")).thenReturn(Optional.of(usuario));
		when(convites.findByUsuarioId(4L)).thenReturn(Optional.of(convite));
		when(tentativas.somar(8L)).thenReturn(ConviteTentativa.LIMITE);

		RegraDeNegocioException erro = assertThrows(
				RegraDeNegocioException.class,
				() -> service.confirmar("ana@casa.com", "000000", "Senha123!"));

		assertTrue(erro.getMessage().contains("Peça um novo código"));
		assertTrue(usuario.isConvitePendente());
	}

	private ConviteAcesso convite(String codigo) {
		ConviteAcesso convite = new ConviteAcesso();
		convite.setId(8L);
		convite.setUsuario(usuario);
		convite.setCodigoHash(encoder.encode(codigo));
		convite.setExpiraEm(Instant.now().plus(10, ChronoUnit.MINUTES));
		convite.setTentativas(0);
		return convite;
	}
}
