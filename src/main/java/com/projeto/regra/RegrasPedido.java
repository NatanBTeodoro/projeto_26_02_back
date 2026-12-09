package com.projeto.regra;

import java.util.List;

import com.projeto.dto.PedidoDTO;
import com.projeto.util.exception.RegraDeNegocioException;

public final class RegrasPedido {

	private RegrasPedido() {
	}

	public static void validar(List<PedidoDTO.ItemCreate> itens) {
		if (itens == null || itens.isEmpty()) {
			throw new RegraDeNegocioException("O pedido precisa de ao menos um item");
		}
		for (PedidoDTO.ItemCreate item : itens) {
			if (item.quantidade() == null || item.quantidade() <= 0) {
				throw new RegraDeNegocioException("A quantidade precisa ser maior que zero");
			}
		}
	}

	public static void validarVenda(
			Integer mesa,
			String nomeCliente,
			List<PedidoDTO.ItemCreate> itens) {
		validar(itens);
		if (mesa == null || mesa < 1) {
			throw new RegraDeNegocioException("Informe o número da mesa");
		}
		if (nomeCliente == null || nomeCliente.isBlank()) {
			throw new RegraDeNegocioException("Informe o nome do cliente");
		}
	}
}
