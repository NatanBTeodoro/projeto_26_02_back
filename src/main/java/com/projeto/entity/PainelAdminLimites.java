package com.projeto.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
		name = "painel_admin_limites",
		uniqueConstraints = @UniqueConstraint(name = "uk_painel_admin_limites", columnNames = { "admin_id" }))
public class PainelAdminLimites {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "admin_id", nullable = false)
	private Long adminId;

	@Column(name = "dias_sem_venda", nullable = false)
	private int diasSemVenda = 7;

	@Column(name = "min_produtos", nullable = false)
	private int minProdutos = 5;

	@Column(name = "min_pedidos", nullable = false)
	private int minPedidos = 10;

	@Column(name = "dependencia_atencao", nullable = false, precision = 5, scale = 2)
	private BigDecimal dependenciaAtencao = new BigDecimal("50");

	@Column(name = "dependencia_critico", nullable = false, precision = 5, scale = 2)
	private BigDecimal dependenciaCritico = new BigDecimal("70");

	@Column(name = "queda_atencao", nullable = false, precision = 5, scale = 2)
	private BigDecimal quedaAtencao = new BigDecimal("20");

	@Column(name = "queda_critico", nullable = false, precision = 5, scale = 2)
	private BigDecimal quedaCritico = new BigDecimal("40");

	@Column(name = "dados_incompletos", nullable = false, precision = 5, scale = 2)
	private BigDecimal dadosIncompletos = new BigDecimal("30");
}
