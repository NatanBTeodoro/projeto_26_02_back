package com.projeto.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.dto.RelatorioVendasDTO;
import com.projeto.service.RelatorioVendasService;

@RestController
@RequestMapping("/api/relatorio-vendas")
public class RelatorioVendasController {

	private final RelatorioVendasService relatorioVendasService;

	public RelatorioVendasController(RelatorioVendasService relatorioVendasService) {
		this.relatorioVendasService = relatorioVendasService;
	}

	@GetMapping
	public RelatorioVendasDTO.Response consultar(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
		return relatorioVendasService.consultar(de, ate);
	}
}
