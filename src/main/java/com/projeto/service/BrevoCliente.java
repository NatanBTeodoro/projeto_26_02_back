package com.projeto.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.projeto.util.exception.RegraDeNegocioException;

@Component
public class BrevoCliente implements EnvioEmail {

	private static final Logger log = LoggerFactory.getLogger(BrevoCliente.class);

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private final String chave;
	private final String remetente;
	private final String remetenteNome;

	public BrevoCliente(
			@Value("${app.brevo.chave:}") String chave,
			@Value("${app.brevo.remetente:}") String remetente,
			@Value("${app.brevo.remetente-nome:Quadrante}") String remetenteNome) {
		this.chave = chave == null ? "" : chave.trim();
		this.remetente = remetente == null ? "" : remetente.trim();
		this.remetenteNome = remetenteNome == null || remetenteNome.isBlank() ? "Quadrante" : remetenteNome.trim();
	}

	@Override
	public void enviarCodigo(String email, String nome, String codigo) {
		if (chave.isBlank() || remetente.isBlank()) {
			throw new RegraDeNegocioException("O envio de e-mail não está configurado. Informe a chave e o remetente do Brevo.");
		}
		String corpo = "{"
				+ "\"sender\":{\"name\":" + texto(remetenteNome) + ",\"email\":" + texto(remetente) + "},"
				+ "\"to\":[{\"email\":" + texto(email) + ",\"name\":" + texto(nome) + "}],"
				+ "\"subject\":\"Código de acesso\","
				+ "\"textContent\":" + texto("Seu código de acesso é " + codigo + ". Ele vale por 30 minutos.")
				+ "}";
		HttpRequest pedido = HttpRequest.newBuilder()
				.uri(URI.create("https://api.brevo.com/v3/smtp/email"))
				.timeout(Duration.ofSeconds(15))
				.header("api-key", chave)
				.header("accept", "application/json")
				.header("content-type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(corpo))
				.build();
		try {
			HttpResponse<String> resposta = http.send(pedido, HttpResponse.BodyHandlers.ofString());
			if (resposta.statusCode() >= 300) {
				log.warn("Brevo recusou o envio com HTTP {}", resposta.statusCode());
				throw new RegraDeNegocioException("Não foi possível enviar o e-mail. Confira a chave e o remetente do Brevo.");
			}
		} catch (RegraDeNegocioException ex) {
			throw ex;
		} catch (Exception ex) {
			log.warn("Falha ao chamar o Brevo");
			throw new RegraDeNegocioException("Não foi possível enviar o e-mail.");
		}
	}

	private static String texto(String valor) {
		String limpo = valor == null ? "" : valor;
		return "\"" + limpo
				.replace("\\", "\\\\")
				.replace("\"", "\\\"")
				.replace("\r", "")
				.replace("\n", "\\n")
				+ "\"";
	}
}
