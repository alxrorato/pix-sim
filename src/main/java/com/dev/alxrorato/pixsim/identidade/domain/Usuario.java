package com.dev.alxrorato.pixsim.identidade.domain;

import java.util.Locale;

public final class Usuario {

	private final String email;
	private final Papel papel;
	private final StatusUsuario status;

	private Usuario(String email, Papel papel, StatusUsuario status) {
		this.email = email;
		this.papel = papel;
		this.status = status;
	}

	public static Usuario cadastrar(String email) {
		return new Usuario(normalizar(email), Papel.CLIENTE, StatusUsuario.ATIVO);
	}

	private static String normalizar(String email) {
		if (email == null || email.isBlank()) {
			throw new EmailInvalidoException();
		}
		return email.strip().toLowerCase(Locale.ROOT);
	}

	public String email() {
		return email;
	}

	public Papel papel() {
		return papel;
	}

	public StatusUsuario status() {
		return status;
	}
}
