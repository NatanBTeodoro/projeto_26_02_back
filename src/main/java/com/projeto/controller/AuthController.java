package com.projeto.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.dto.ConviteDTO;
import com.projeto.dto.LoginRequest;
import com.projeto.dto.SenhaDTO;
import com.projeto.dto.UsuarioDTO;
import com.projeto.service.AuthService;
import com.projeto.service.ConviteService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;
	private final ConviteService conviteService;

	public AuthController(AuthService authService, ConviteService conviteService) {
		this.authService = authService;
		this.conviteService = conviteService;
	}

	@PostMapping("/login")
	public UsuarioDTO.Sessao login(@Valid @RequestBody LoginRequest pedido) {
		return authService.entrar(pedido);
	}

	@PostMapping("/convite/confirmar")
	public UsuarioDTO.Sessao confirmarConvite(@Valid @RequestBody ConviteDTO.Confirmar pedido) {
		return conviteService.confirmar(pedido.email(), pedido.codigo(), pedido.senha());
	}

	@PostMapping("/convite/reenviar")
	public ResponseEntity<Void> reenviarConvite(@Valid @RequestBody ConviteDTO.Reenvio pedido) {
		conviteService.reenviarPublico(pedido.email());
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/eu")
	public UsuarioDTO.Response eu() {
		return authService.eu();
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		authService.sair();
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/senha")
	public ResponseEntity<Void> trocarSenha(@Valid @RequestBody SenhaDTO.Troca dto) {
		authService.trocarSenha(dto);
		return ResponseEntity.noContent().build();
	}
}
