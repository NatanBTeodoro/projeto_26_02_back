package com.projeto.dto;

import com.projeto.util.SenhaValida;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ConviteDTO {

	private ConviteDTO() {
	}

	public record Confirmar(
			@NotBlank(message = "Informe o e-mail") @Email(message = "Informe um e-mail válido") @Size(max = 255) String email,
			@NotBlank(message = "Informe o código") @Pattern(regexp = "\\d{6}", message = "O código tem 6 dígitos") String codigo,
			@NotBlank(message = "Informe a senha") @SenhaValida String senha) {
	}

	public record Reenvio(
			@NotBlank(message = "Informe o e-mail") @Email(message = "Informe um e-mail válido") @Size(max = 255) String email) {
	}
}
