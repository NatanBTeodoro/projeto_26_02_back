package com.projeto.controller;

import java.time.LocalDate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.analise.PeriodoConsulta;

@RestController
@RequestMapping("/api/calendario")
public class CalendarioController {

	public record Resposta(LocalDate hoje, String fuso) {
	}

	@GetMapping
	public Resposta hoje() {
		return new Resposta(LocalDate.now(PeriodoConsulta.FUSO), PeriodoConsulta.FUSO.getId());
	}
}
