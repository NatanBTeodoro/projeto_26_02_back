package com.projeto.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class RelatorioVendasDTO {

	private RelatorioVendasDTO() {
	}

	public record MaisVendido(Long produtoId, String nome, long quantidade) {
	}

	public record PedidoLinha(
			Long id,
			Instant dataHora,
			Integer comandaNumero,
			Integer mesa,
			String nomeCliente,
			String itens,
			BigDecimal total) {
	}

	public record Casa(
			long id,
			String nome,
			long totalPedidos,
			BigDecimal faturamento,
			BigDecimal custoBruto,
			BigDecimal lucroBruto,
			MaisVendido maisVendido,
			List<PedidoLinha> pedidos) {
	}

	public record Response(
			LocalDate de,
			LocalDate ate,
			String restauranteNome,
			boolean rede,
			long totalPedidos,
			BigDecimal faturamento,
			BigDecimal custoBruto,
			BigDecimal lucroBruto,
			MaisVendido maisVendido,
			List<PedidoLinha> pedidos,
			List<Casa> casas) {
	}
}
