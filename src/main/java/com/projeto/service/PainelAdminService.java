package com.projeto.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.analise.LimitesPainelAdmin;
import com.projeto.analise.PainelAdmin;
import com.projeto.analise.PeriodoConsulta;
import com.projeto.dto.PainelAdminDTO;
import com.projeto.entity.PainelAdminLimites;
import com.projeto.entity.Produto;
import com.projeto.entity.Restaurante;
import com.projeto.entity.Usuario;
import com.projeto.entity.enums.StatusRestaurante;
import com.projeto.repository.PainelAdminLimitesRepository;
import com.projeto.repository.PedidoRepository;
import com.projeto.repository.ProdutoRepository;
import com.projeto.repository.RestauranteRepository;
import com.projeto.seguranca.EscopoOperacao;
import com.projeto.util.exception.RegraDeNegocioException;

@Service
@Transactional(readOnly = true)
public class PainelAdminService {

	private static final int DIAS_MIN = 1;
	private static final int DIAS_MAX = 90;
	private static final int AMOSTRA_MIN = 1;
	private static final int AMOSTRA_MAX = 1000;
	private static final BigDecimal PERC_MIN = BigDecimal.ONE;
	private static final BigDecimal PERC_MAX = new BigDecimal("100");

	private final PedidoRepository pedidoRepository;
	private final RestauranteRepository restauranteRepository;
	private final ProdutoRepository produtoRepository;
	private final PainelAdminLimitesRepository limitesRepository;
	private final EscopoOperacao escopo;

	public PainelAdminService(
			PedidoRepository pedidoRepository,
			RestauranteRepository restauranteRepository,
			ProdutoRepository produtoRepository,
			PainelAdminLimitesRepository limitesRepository,
			EscopoOperacao escopo) {
		this.pedidoRepository = pedidoRepository;
		this.restauranteRepository = restauranteRepository;
		this.produtoRepository = produtoRepository;
		this.limitesRepository = limitesRepository;
		this.escopo = escopo;
	}

	public PainelAdminDTO.Response consultar(LocalDate de, LocalDate ate) {
		Usuario admin = EscopoOperacao.administrador(escopo.usuario());
		LimitesPainelAdmin limites = carregarLimites(admin.getId());
		PeriodoConsulta.Intervalo periodo = PeriodoConsulta.exigir(de, ate);
		PeriodoConsulta.Intervalo anterior = PeriodoConsulta.anterior(de, ate);
		LocalDate hoje = LocalDate.now(PeriodoConsulta.FUSO);
		Instant inicioRecente = PeriodoConsulta.inicio(hoje.minusDays(limites.diasSemVenda() - 1L));
		Instant fimRecente = PeriodoConsulta.fimExclusivo(hoje);

		List<Restaurante> ativos = restauranteRepository.findByAdminIdAndStatusOrderByNomeAsc(
				admin.getId(), StatusRestaurante.ATIVO);
		List<Long> ids = ativos.stream().map(Restaurante::getId).toList();
		Instant primeira = ids.isEmpty() ? null : pedidoRepository.primeiraVendaAtiva(ids);
		boolean semPeriodoAnterior = primeira == null || !primeira.isBefore(periodo.inicio());
		List<com.projeto.entity.Pedido> atuais = ids.isEmpty()
				? List.of()
				: pedidoRepository.findByRestauranteIdInAndDataHoraGreaterThanEqualAndDataHoraLessThan(ids, periodo.inicio(), periodo.fim());
		List<com.projeto.entity.Pedido> anteriores = ids.isEmpty() || semPeriodoAnterior
				? List.of()
				: pedidoRepository.findByRestauranteIdInAndDataHoraGreaterThanEqualAndDataHoraLessThan(
						ids, anterior.inicio(), anterior.fim());
		List<com.projeto.entity.Pedido> recentes = ids.isEmpty()
				? List.of()
				: pedidoRepository.findByRestauranteIdInAndDataHoraGreaterThanEqualAndDataHoraLessThan(
						ids, inicioRecente, fimRecente);
		List<PainelAdmin.Cardapio> cardapios = cardapios(ids);
		return PainelAdmin.montar(
				ativos,
				atuais,
				anteriores,
				recentes,
				cardapios,
				semPeriodoAnterior,
				de,
				ate,
				anterior.de(),
				anterior.ate(),
				limites);
	}

	public PainelAdminDTO.Limites lerLimites() {
		Usuario admin = EscopoOperacao.administrador(escopo.usuario());
		return paraDto(carregarLimites(admin.getId()));
	}

	@Transactional
	public PainelAdminDTO.Limites salvarLimites(PainelAdminDTO.Limites dto) {
		Usuario admin = EscopoOperacao.administrador(escopo.usuario());
		validar(dto);
		PainelAdminLimites entidade = limitesRepository.findByAdminId(admin.getId())
				.orElseGet(PainelAdminLimites::new);
		entidade.setAdminId(admin.getId());
		entidade.setDiasSemVenda(dto.diasSemVenda());
		entidade.setMinProdutos(dto.minProdutos());
		entidade.setMinPedidos(dto.minPedidos());
		entidade.setDependenciaAtencao(escala(dto.dependenciaAtencao()));
		entidade.setDependenciaCritico(escala(dto.dependenciaCritico()));
		entidade.setQuedaAtencao(escala(dto.quedaAtencao()));
		entidade.setQuedaCritico(escala(dto.quedaCritico()));
		entidade.setDadosIncompletos(escala(dto.dadosIncompletos()));
		limitesRepository.save(entidade);
		return paraDto(LimitesPainelAdmin.de(entidade));
	}

	private LimitesPainelAdmin carregarLimites(Long adminId) {
		return limitesRepository.findByAdminId(adminId)
				.map(LimitesPainelAdmin::de)
				.orElseGet(LimitesPainelAdmin::padrao);
	}

	private static PainelAdminDTO.Limites paraDto(LimitesPainelAdmin limites) {
		return new PainelAdminDTO.Limites(
				limites.diasSemVenda(),
				limites.minProdutos(),
				limites.minPedidos(),
				limites.dependenciaAtencao(),
				limites.dependenciaCritico(),
				limites.quedaAtencao(),
				limites.quedaCritico(),
				limites.dadosIncompletos());
	}

	private static void validar(PainelAdminDTO.Limites dto) {
		if (dto == null) {
			throw new RegraDeNegocioException("Informe os limites do painel");
		}
		if (dto.diasSemVenda() < DIAS_MIN || dto.diasSemVenda() > DIAS_MAX) {
			throw new RegraDeNegocioException("Dias sem venda precisa estar entre " + DIAS_MIN + " e " + DIAS_MAX);
		}
		if (dto.minProdutos() < AMOSTRA_MIN || dto.minProdutos() > AMOSTRA_MAX) {
			throw new RegraDeNegocioException("Mínimo de produtos precisa estar entre " + AMOSTRA_MIN + " e " + AMOSTRA_MAX);
		}
		if (dto.minPedidos() < AMOSTRA_MIN || dto.minPedidos() > AMOSTRA_MAX) {
			throw new RegraDeNegocioException("Mínimo de pedidos precisa estar entre " + AMOSTRA_MIN + " e " + AMOSTRA_MAX);
		}
		exigirPercentual("Dependência (atenção)", dto.dependenciaAtencao());
		exigirPercentual("Dependência (crítico)", dto.dependenciaCritico());
		exigirPercentual("Queda de lucro (atenção)", dto.quedaAtencao());
		exigirPercentual("Queda de lucro (crítico)", dto.quedaCritico());
		exigirPercentual("Produtos sem custo", dto.dadosIncompletos());
		if (dto.dependenciaAtencao().compareTo(dto.dependenciaCritico()) > 0) {
			throw new RegraDeNegocioException("Dependência (atenção) não pode passar do crítico");
		}
		if (dto.quedaAtencao().compareTo(dto.quedaCritico()) > 0) {
			throw new RegraDeNegocioException("Queda de lucro (atenção) não pode passar do crítico");
		}
	}

	private static void exigirPercentual(String rotulo, BigDecimal valor) {
		if (valor == null || valor.compareTo(PERC_MIN) < 0 || valor.compareTo(PERC_MAX) > 0) {
			throw new RegraDeNegocioException(rotulo + " precisa estar entre 1 e 100");
		}
	}

	private static BigDecimal escala(BigDecimal valor) {
		return valor.setScale(2, java.math.RoundingMode.HALF_UP);
	}

	private List<PainelAdmin.Cardapio> cardapios(List<Long> ids) {
		if (ids.isEmpty()) {
			return List.of();
		}
		java.util.Map<Long, int[]> contagem = new java.util.HashMap<>();
		for (Long id : ids) {
			contagem.put(id, new int[2]);
		}
		for (Produto produto : produtoRepository.findByRestauranteIdIn(ids)) {
			if (!produto.isAtivo() || produto.getRestaurante() == null) {
				continue;
			}
			int[] valores = contagem.get(produto.getRestaurante().getId());
			if (valores == null) {
				continue;
			}
			valores[0]++;
			if (produto.getCustoAtual() == null) {
				valores[1]++;
			}
		}
		return contagem.entrySet().stream()
				.map(entrada -> new PainelAdmin.Cardapio(entrada.getKey(), entrada.getValue()[0], entrada.getValue()[1]))
				.toList();
	}
}
