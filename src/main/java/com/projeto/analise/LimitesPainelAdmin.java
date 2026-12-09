package com.projeto.analise;

import java.math.BigDecimal;

import com.projeto.entity.PainelAdminLimites;

public record LimitesPainelAdmin(
		int minProdutos,
		int minPedidos,
		int diasSemVenda,
		BigDecimal dependenciaAtencao,
		BigDecimal dependenciaCritico,
		BigDecimal quedaAtencao,
		BigDecimal quedaCritico,
		BigDecimal dadosIncompletos,
		BigDecimal margemAbaixo,
		BigDecimal vacaLimite,
		BigDecimal tetoVariacao) {

	public static LimitesPainelAdmin padrao() {
		return new LimitesPainelAdmin(
				5,
				10,
				7,
				new BigDecimal("50"),
				new BigDecimal("70"),
				new BigDecimal("20"),
				new BigDecimal("40"),
				new BigDecimal("30"),
				new BigDecimal("10"),
				new BigDecimal("60"),
				new BigDecimal("999"));
	}

	public static LimitesPainelAdmin de(PainelAdminLimites entidade) {
		LimitesPainelAdmin base = padrao();
		if (entidade == null) {
			return base;
		}
		return new LimitesPainelAdmin(
				entidade.getMinProdutos(),
				entidade.getMinPedidos(),
				entidade.getDiasSemVenda(),
				entidade.getDependenciaAtencao(),
				entidade.getDependenciaCritico(),
				entidade.getQuedaAtencao(),
				entidade.getQuedaCritico(),
				entidade.getDadosIncompletos(),
				base.margemAbaixo(),
				base.vacaLimite(),
				base.tetoVariacao());
	}

	public LimitesPainelAdmin comDiasSemVenda(int dias) {
		return new LimitesPainelAdmin(
				minProdutos,
				minPedidos,
				dias,
				dependenciaAtencao,
				dependenciaCritico,
				quedaAtencao,
				quedaCritico,
				dadosIncompletos,
				margemAbaixo,
				vacaLimite,
				tetoVariacao);
	}
}
