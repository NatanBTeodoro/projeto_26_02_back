package com.projeto.regra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.projeto.dto.PedidoDTO;
import com.projeto.util.exception.RegraDeNegocioException;

class RegrasPedidoTest {

	@Test
	void rejeitaPedidoVazio() {
		RegraDeNegocioException erro = assertThrows(
				RegraDeNegocioException.class,
				() -> RegrasPedido.validar(List.of()));
		assertEquals("O pedido precisa de ao menos um item", erro.getMessage());
	}

	@Test
	void rejeitaQuantidadeZero() {
		RegraDeNegocioException erro = assertThrows(
				RegraDeNegocioException.class,
				() -> RegrasPedido.validar(List.of(new PedidoDTO.ItemCreate(1L, 0))));
		assertEquals("A quantidade precisa ser maior que zero", erro.getMessage());
	}
}
