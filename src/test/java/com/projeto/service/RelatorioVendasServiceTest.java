package com.projeto.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.projeto.dto.RelatorioVendasDTO;
import com.projeto.entity.Categoria;
import com.projeto.entity.Pedido;
import com.projeto.entity.PedidoItem;
import com.projeto.entity.Produto;
import com.projeto.entity.Restaurante;
import com.projeto.entity.enums.StatusPedido;

class RelatorioVendasServiceTest {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	@Test
	void pedidosPagosGeramMetricasEMaisVendido() {
		Produto pizza = produto(1L, "Pizza");
		Produto suco = produto(2L, "Suco");
		List<Pedido> pedidos = List.of(
				pedido(LocalDate.of(2026, 10, 1), StatusPedido.PAGO, pizza, 2, "20.00", "10.00", null),
				pedido(LocalDate.of(2026, 10, 1), StatusPedido.PAGO, suco, 1, "8.00", "3.00", null),
				pedido(LocalDate.of(2026, 10, 3), StatusPedido.PAGO, pizza, 1, "20.00", "10.00", null),
				pedido(LocalDate.of(2026, 10, 3), StatusPedido.ESTORNADO, pizza, 9, "20.00", "10.00", null));

		RelatorioVendasDTO.Response relatorio = RelatorioVendasService.montarCasa(
				LocalDate.of(2026, 10, 1),
				LocalDate.of(2026, 10, 3),
				"Casa Teste",
				pedidos);

		assertFalse(relatorio.rede());
		assertEquals("Casa Teste", relatorio.restauranteNome());
		assertEquals(3, relatorio.totalPedidos());
		assertEquals(new BigDecimal("68.00"), relatorio.faturamento());
		assertEquals(new BigDecimal("33.00"), relatorio.custoBruto());
		assertEquals(new BigDecimal("35.00"), relatorio.lucroBruto());
		assertEquals("Pizza", relatorio.maisVendido().nome());
		assertEquals(3, relatorio.maisVendido().quantidade());
		assertEquals(3, relatorio.pedidos().size());
		RelatorioVendasDTO.PedidoLinha linhaPizza = relatorio.pedidos().stream()
				.filter(linha -> "2× Pizza".equals(linha.itens()))
				.findFirst()
				.orElseThrow();
		assertEquals(new BigDecimal("40.00"), linhaPizza.total());
	}

	@Test
	void periodoSemVendasFicaZerado() {
		RelatorioVendasDTO.Response relatorio = RelatorioVendasService.montarCasa(
				LocalDate.of(2026, 10, 2),
				LocalDate.of(2026, 10, 2),
				"Casa Vazia",
				List.of());

		assertEquals(0, relatorio.totalPedidos());
		assertEquals(new BigDecimal("0.00"), relatorio.faturamento());
		assertEquals(new BigDecimal("0.00"), relatorio.custoBruto());
		assertEquals(new BigDecimal("0.00"), relatorio.lucroBruto());
		assertNull(relatorio.maisVendido());
		assertEquals(0, relatorio.pedidos().size());
	}

	@Test
	void redeSeparaMetricasPorRestaurante() {
		Restaurante norte = casa(1L, "Norte");
		Restaurante sul = casa(2L, "Sul");
		Restaurante leste = casa(3L, "Leste");
		Produto pizza = produto(1L, "Pizza");
		Produto suco = produto(2L, "Suco");
		List<Pedido> pedidos = List.of(
				pedido(LocalDate.of(2026, 10, 1), StatusPedido.PAGO, pizza, 2, "20.00", "10.00", norte),
				pedido(LocalDate.of(2026, 10, 1), StatusPedido.PAGO, suco, 1, "8.00", "3.00", sul));

		RelatorioVendasDTO.Response relatorio = RelatorioVendasService.montarRede(
				LocalDate.of(2026, 10, 1),
				LocalDate.of(2026, 10, 1),
				List.of(norte, sul, leste),
				pedidos);

		assertTrue(relatorio.rede());
		assertEquals(2, relatorio.totalPedidos());
		assertEquals(new BigDecimal("48.00"), relatorio.faturamento());
		assertEquals(2, relatorio.casas().size());
		assertEquals("Norte", relatorio.casas().get(0).nome());
		assertEquals(1, relatorio.casas().get(0).totalPedidos());
		assertEquals(new BigDecimal("40.00"), relatorio.casas().get(0).faturamento());
		assertEquals(1, relatorio.casas().get(0).pedidos().size());
		assertEquals("2× Pizza", relatorio.casas().get(0).pedidos().get(0).itens());
		assertEquals("Sul", relatorio.casas().get(1).nome());
		assertEquals(new BigDecimal("8.00"), relatorio.casas().get(1).faturamento());
		assertEquals(1, relatorio.casas().get(1).pedidos().size());
	}

	private static Restaurante casa(Long id, String nome) {
		Restaurante restaurante = new Restaurante();
		restaurante.setId(id);
		restaurante.setNome(nome);
		return restaurante;
	}

	private static Produto produto(Long id, String nome) {
		Categoria categoria = new Categoria();
		categoria.setNome("Geral");
		Produto produto = new Produto();
		produto.setId(id);
		produto.setNome(nome);
		produto.setCategoria(categoria);
		return produto;
	}

	private static Pedido pedido(
			LocalDate dia,
			StatusPedido status,
			Produto produto,
			int quantidade,
			String preco,
			String custo,
			Restaurante restaurante) {
		Pedido pedido = new Pedido();
		pedido.setStatus(status);
		pedido.setRestaurante(restaurante);
		pedido.setDataHora(ZonedDateTime.of(dia.getYear(), dia.getMonthValue(), dia.getDayOfMonth(), 12, 0, 0, 0, FUSO).toInstant());
		PedidoItem item = new PedidoItem();
		item.setPedido(pedido);
		item.setProduto(produto);
		item.setQuantidade(quantidade);
		item.setPrecoUnitario(new BigDecimal(preco));
		item.setCustoUnitario(new BigDecimal(custo));
		pedido.getItens().add(item);
		return pedido;
	}
}
