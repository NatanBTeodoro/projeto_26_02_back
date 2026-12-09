package com.projeto.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.projeto.repository.UsuarioRepository;
import com.projeto.seguranca.FiltroToken;
import com.projeto.seguranca.JsonAuthHandlers;
import com.projeto.service.FuncaoConsulta;

@Configuration
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.origens:http://localhost:5173}") String origens) {
		CorsConfiguration cors = new CorsConfiguration();
		for (String origem : origens.split(",")) {
			String limpa = origem.trim();
			if (!limpa.isEmpty()) {
				cors.addAllowedOrigin(limpa);
			}
		}
		cors.addAllowedHeader("*");
		cors.addAllowedMethod("*");
		cors.addExposedHeader(HttpHeaders.CONTENT_DISPOSITION);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", cors);
		return source;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JsonAuthHandlers jsonAuth,
			UsuarioRepository usuarios,
			ObjectProvider<FuncaoConsulta> funcoes,
			CorsConfigurationSource corsConfigurationSource) throws Exception {
		http
				.cors(cors -> cors.configurationSource(corsConfigurationSource))
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.addFilterBefore(new FiltroToken(usuarios, funcoes.getIfAvailable()), AuthorizationFilter.class)
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(jsonAuth)
						.accessDeniedHandler(jsonAuth))
				.headers(headers -> headers
						.contentTypeOptions(org.springframework.security.config.Customizer.withDefaults())
						.frameOptions(frame -> frame.deny())
						.referrerPolicy(politica -> politica
								.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
						.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'")))
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/convite/confirmar", "/api/auth/convite/reenviar").permitAll()
						.requestMatchers("/api/ti/**").hasRole("TI")
						.requestMatchers(HttpMethod.PUT, "/api/reclamacoes/**").hasAnyRole("TI", "ADMINISTRADOR")
						.requestMatchers("/api/reclamacoes/**").hasAnyRole("TI", "ADMINISTRADOR", "GESTOR")
						.requestMatchers("/api/restaurantes/**").hasRole("ADMINISTRADOR")
						.requestMatchers("/api/curva-abc/**").hasRole("ADMINISTRADOR")
						.requestMatchers("/api/painel-admin/**").hasRole("ADMINISTRADOR")
						.requestMatchers("/api/usuarios", "/api/usuarios/**").hasAnyRole("ADMINISTRADOR", "GESTOR")
						.requestMatchers(HttpMethod.POST, "/api/comandas/*/fechar").hasAnyAuthority("FUNCAO_COMANDA_FECHAR")
						.requestMatchers(HttpMethod.POST, "/api/pedidos/*/estorno").hasAnyAuthority("FUNCAO_PEDIDO_ESTORNAR_PAGO")
						.requestMatchers(HttpMethod.POST, "/api/pedidos/*/cancelamento").hasAnyAuthority("FUNCAO_PEDIDO_CANCELAR")
						.requestMatchers(HttpMethod.POST, "/api/categorias", "/api/categorias/**").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_CARDAPIO_ESCREVER")
						.requestMatchers(HttpMethod.PUT, "/api/categorias", "/api/categorias/**").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_CARDAPIO_ESCREVER")
						.requestMatchers(HttpMethod.POST, "/api/produtos/importar/confirmar").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_CARDAPIO_ESCREVER")
						.requestMatchers(HttpMethod.POST, "/api/produtos").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_CARDAPIO_ESCREVER")
						.requestMatchers(HttpMethod.PUT, "/api/produtos", "/api/produtos/**").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_CARDAPIO_ESCREVER")
						.requestMatchers(HttpMethod.GET, "/api/dashboard").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_ANALISE_VER_OPERACIONAL", "FUNCAO_ANALISE_VER_FINANCEIRO")
						.requestMatchers(HttpMethod.GET, "/api/relatorio-vendas").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_ANALISE_VER_OPERACIONAL", "FUNCAO_ANALISE_VER_FINANCEIRO")
						.requestMatchers(HttpMethod.GET, "/api/analise", "/api/analise/**").hasAnyAuthority("ROLE_GESTOR", "ROLE_ADMINISTRADOR", "FUNCAO_ANALISE_VER_OPERACIONAL", "FUNCAO_ANALISE_VER_FINANCEIRO")
						.requestMatchers("/api/admin/funcoes", "/api/admin/funcoes/**").hasAnyAuthority("ROLE_ADMINISTRADOR", "FUNCAO_CATALOGO_FUNCOES_GERIR")
						.requestMatchers("/api/admin/cargos", "/api/admin/cargos/**").hasAnyAuthority("ROLE_ADMINISTRADOR", "FUNCAO_CATALOGO_FUNCOES_GERIR")
						.requestMatchers("/api/auditoria/permissoes", "/api/auditoria/permissoes/**").hasAnyAuthority("ROLE_ADMINISTRADOR", "FUNCAO_AUDITORIA_VER")
						.anyRequest().authenticated());

		return http.build();
	}
}
