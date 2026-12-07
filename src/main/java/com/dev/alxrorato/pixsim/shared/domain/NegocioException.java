package com.dev.alxrorato.pixsim.shared.domain;

public abstract class NegocioException extends RuntimeException {

	private final String codigo;

	protected NegocioException(String codigo, String mensagem) {
		super(mensagem);
		this.codigo = codigo;
	}

	public String codigo() {
		return codigo;
	}
}
