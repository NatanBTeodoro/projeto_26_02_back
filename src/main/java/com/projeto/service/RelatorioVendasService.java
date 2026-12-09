package com.projeto.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.analise.ClassificadorCardapio;
import com.projeto.analise.LeituraVendas;
import com.projeto.analise.PeriodoConsulta;
import com.projeto.dto.RelatorioVendasDTO;
import com.projeto.entity.Pedido;
import com.projeto.entity.PedidoItem;
import com.projeto.entity.Restaurante;
import com.projeto.entity.Usuario;
import com.projeto.entity.enums.AuthorityFuncao;
import com.projeto.entity.enums.Perfil;
import com.projeto.entity.enums.StatusPedido;
import com.projeto.entity.enums.StatusRestaurante;
import com.projeto.repository.PedidoRepository;
import com.projeto.repository.RestauranteRepository;
import com.projeto.seguranca.EscopoOperacao;

@Service
@Transactional(readOnly = true)
public class RelatorioVendasService {

	private final PedidoRepository pedidoRepository;
	private final RestauranteRepository restauranteRepository;
	private final EscopoOperacao escopo;
	private final Autorizacao autorizacao;

	public RelatorioVendasService(
			PedidoRepository pedidoRepository,
			RestauranteRepository restauranteRepository,
			EscopoOperacao escopo,
			Autorizacao autorizacao) {
		this.pedidoRepository = pedidoRepository;
		this.restauranteRepository = restauranteRepository;
		this.escopo = escopo;
		this.autorizacao = autorizacao;
	}

	public RelatorioVendasDTO.Response consultar(LocalDate de, LocalDate ate) {
		PeriodoConsulta.Intervalo periodo = PeriodoConsulta.exigir(de, ate);
		Usuario atual = escopo.usuario();
		if (atual.getPerfil() == Perfil.ADMINISTRADOR && escopo.restauranteInformado().isEmpty()) {
			return consultarRede(atual, de, ate, periodo);
		}
		return consultarCasa(de, ate, periodo);
	}

	private RelatorioVendasDTO.Response consultarCasa(LocalDate de, LocalDate ate, PeriodoConsulta.Intervalo periodo) {
		exigirAnalise();
		Restaurante restaurante = escopo.restauranteDoContexto();
		List<Pedido> pedidos = pedidoRepository.findByRestauranteIdAndDataHoraGreaterThanEqualAndDataHoraLessThan(
				restaurante.getId(), periodo.inicio(), periodo.fim());
		RelatorioVendasDTO.Response cheio = montarCasa(de, ate, restaurante.getNome(), pedidos);
		if (autorizacao.tem(AuthorityFuncao.ANALISE_VER_FINANCEIRO) || escopo.usuario().getPerfil() == Perfil.ADMINISTRADOR) {
			return cheio;
		}
		if (!autorizacao.tem(AuthorityFuncao.ANALISE_VER_OPERACIONAL)) {
			throw new AccessDeniedException("Acesso negado");
		}
		List<RelatorioVendasDTO.PedidoLinha> semValores = cheio.pedidos().stream()
				.map(pedido -> new RelatorioVendasDTO.PedidoLinha(
						pedido.id(),
						pedido.dataHora(),
						pedido.comandaNumero(),
						pedido.mesa(),
						pedido.nomeCliente(),
						pedido.itens(),
						null))
				.toList();
		return new RelatorioVendasDTO.Response(
				cheio.de(),
				cheio.ate(),
				cheio.restauranteNome(),
				false,
				cheio.totalPedidos(),
				null,
				null,
				null,
				cheio.maisVendido(),
				semValores,
				List.of());
	}

	private RelatorioVendasDTO.Response consultarRede(
			Usuario admin,
			LocalDate de,
			LocalDate ate,
			PeriodoConsulta.Intervalo periodo) {
		EscopoOperacao.administrador(admin);
		List<Restaurante> ativos = restauranteRepository.findByAdminIdAndStatusOrderByNomeAsc(
				admin.getId(), StatusRestaurante.ATIVO);
		List<Long> ids = ativos.stream().map(Restaurante::getId).toList();
		List<Pedido> pedidos = ids.isEmpty()
				? List.of()
				: pedidoRepository.findByRestauranteIdInAndDataHoraGreaterThanEqualAndDataHoraLessThan(
						ids, periodo.inicio(), periodo.fim());
		return montarRede(de, ate, ativos, pedidos);
	}

	private void exigirAnalise() {
		Usuario atual = escopo.usuario();
		if (atual.getPerfil() == Perfil.ADMINISTRADOR || atual.getPerfil() == Perfil.GESTOR) {
			return;
		}
		if (!autorizacao.tem(AuthorityFuncao.ANALISE_VER_FINANCEIRO)
				&& !autorizacao.tem(AuthorityFuncao.ANALISE_VER_OPERACIONAL)) {
			throw new AccessDeniedException("Acesso negado");
		}
	}

	static RelatorioVendasDTO.Response montarCasa(
			LocalDate de,
			LocalDate ate,
			String restauranteNome,
			List<Pedido> pedidos) {
		List<ClassificadorCardapio.Linha> linhas = LeituraVendas.linhasAtivas(pedidos);
		long totalPedidos = LeituraVendas.contarPedidosAtivos(pedidos);
		LeituraVendas.Resumo resumo = LeituraVendas.resumir(linhas);
		return new RelatorioVendasDTO.Response(
				de,
				ate,
				restauranteNome,
				false,
				totalPedidos,
				resumo.faturamentoTotal(),
				resumo.custoBruto(),
				resumo.lucroBruto(),
				maisVendido(linhas),
				linhasPedidos(pedidos),
				List.of());
	}

	static RelatorioVendasDTO.Response montarRede(
			LocalDate de,
			LocalDate ate,
			List<Restaurante> restaurantes,
			List<Pedido> pedidos) {
		Map<Long, List<Pedido>> porCasa = new HashMap<>();
		for (Restaurante restaurante : restaurantes) {
			porCasa.put(restaurante.getId(), new ArrayList<>());
		}
		for (Pedido pedido : pedidos) {
			if (pedido.getRestaurante() == null) {
				continue;
			}
			List<Pedido> lista = porCasa.get(pedido.getRestaurante().getId());
			if (lista != null) {
				lista.add(pedido);
			}
		}
		List<RelatorioVendasDTO.Casa> casas = new ArrayList<>();
		long totalPedidos = 0;
		BigDecimal faturamento = BigDecimal.ZERO;
		BigDecimal custo = BigDecimal.ZERO;
		BigDecimal lucro = BigDecimal.ZERO;
		List<ClassificadorCardapio.Linha> linhasRede = new ArrayList<>();
		for (Restaurante restaurante : restaurantes) {
			List<Pedido> daCasa = porCasa.getOrDefault(restaurante.getId(), List.of());
			List<ClassificadorCardapio.Linha> linhas = LeituraVendas.linhasAtivas(daCasa);
			linhasRede.addAll(linhas);
			LeituraVendas.Resumo resumo = LeituraVendas.resumir(linhas);
			long pedidosCasa = LeituraVendas.contarPedidosAtivos(daCasa);
			totalPedidos += pedidosCasa;
			faturamento = faturamento.add(resumo.faturamentoTotal());
			custo = custo.add(resumo.custoBruto());
			lucro = lucro.add(resumo.lucroBruto());
			if (pedidosCasa == 0) {
				continue;
			}
			casas.add(new RelatorioVendasDTO.Casa(
					restaurante.getId(),
					restaurante.getNome(),
					pedidosCasa,
					resumo.faturamentoTotal(),
					resumo.custoBruto(),
					resumo.lucroBruto(),
					maisVendido(linhas),
					linhasPedidos(daCasa)));
		}
		casas.sort(Comparator.comparing(RelatorioVendasDTO.Casa::nome, String.CASE_INSENSITIVE_ORDER));
		return new RelatorioVendasDTO.Response(
				de,
				ate,
				"Rede",
				true,
				totalPedidos,
				faturamento.setScale(2, RoundingMode.HALF_UP),
				custo.setScale(2, RoundingMode.HALF_UP),
				lucro.setScale(2, RoundingMode.HALF_UP),
				maisVendido(linhasRede),
				List.of(),
				casas);
	}

	private static List<RelatorioVendasDTO.PedidoLinha> linhasPedidos(List<Pedido> pedidos) {
		List<RelatorioVendasDTO.PedidoLinha> saida = new ArrayList<>();
		for (Pedido pedido : pedidos) {
			if (pedido.getStatus() != StatusPedido.PAGO) {
				continue;
			}
			saida.add(new RelatorioVendasDTO.PedidoLinha(
					pedido.getId(),
					pedido.getDataHora(),
					pedido.getComanda() == null ? null : pedido.getComanda().getNumero(),
					pedido.getMesa(),
					pedido.getNomeCliente(),
					resumoItens(pedido),
					totalDoPedido(pedido)));
		}
		saida.sort(Comparator.comparing(RelatorioVendasDTO.PedidoLinha::dataHora,
				Comparator.nullsLast(Comparator.reverseOrder())));
		return saida;
	}

	private static String resumoItens(Pedido pedido) {
		return pedido.getItens().stream()
				.map(item -> item.getQuantidade() + "× " + nomeProduto(item))
				.collect(Collectors.joining(", "));
	}

	private static String nomeProduto(PedidoItem item) {
		if (item.getProduto() != null && item.getProduto().getNome() != null) {
			return item.getProduto().getNome();
		}
		return "Item";
	}

	private static BigDecimal totalDoPedido(Pedido pedido) {
		BigDecimal total = BigDecimal.ZERO;
		for (PedidoItem item : pedido.getItens()) {
			if (item.getPrecoUnitario() == null) {
				continue;
			}
			total = total.add(item.getPrecoUnitario().multiply(BigDecimal.valueOf(item.getQuantidade())));
		}
		return total.setScale(2, RoundingMode.HALF_UP);
	}

	private static RelatorioVendasDTO.MaisVendido maisVendido(List<ClassificadorCardapio.Linha> linhas) {
		Map<Long, Acumulo> porProduto = new HashMap<>();
		for (ClassificadorCardapio.Linha linha : linhas) {
			porProduto.computeIfAbsent(linha.produtoId(), id -> new Acumulo(id, linha.nome()))
					.somar(linha.quantidade());
		}
		return porProduto.values().stream()
				.sorted(Comparator.comparingLong(Acumulo::quantidade).reversed()
						.thenComparing(Acumulo::nome, String.CASE_INSENSITIVE_ORDER))
				.findFirst()
				.map(item -> new RelatorioVendasDTO.MaisVendido(item.produtoId, item.nome, item.quantidade))
				.orElse(null);
	}

	private static final class Acumulo {
		private final Long produtoId;
		private final String nome;
		private long quantidade;

		private Acumulo(Long produtoId, String nome) {
			this.produtoId = produtoId;
			this.nome = nome;
		}

		private void somar(int quantidade) {
			this.quantidade += quantidade;
		}

		private long quantidade() {
			return quantidade;
		}

		private String nome() {
			return nome;
		}
	}
}
