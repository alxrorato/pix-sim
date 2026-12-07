package com.dev.alxrorato.pixsim.identidade.domain;

import com.dev.alxrorato.pixsim.shared.domain.NegocioException;

public final class EmailInvalidoException extends NegocioException {

	public EmailInvalidoException() {
		super("EMAIL_INVALIDO", "E-mail inválido");
	}
}
