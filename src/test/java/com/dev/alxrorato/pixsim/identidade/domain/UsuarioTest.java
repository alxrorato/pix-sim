package com.dev.alxrorato.pixsim.identidade.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.dev.alxrorato.pixsim.shared.domain.NegocioException;

class UsuarioTest {

	@Test
	@DisplayName("RN-AUT-01: o cadastro cria o acesso com o e-mail informado, papel CLIENTE e status ATIVO")
	void RN_AUT_01_cadastroCriaAcessoClienteAtivo() {
		Usuario usuario = Usuario.cadastrar("ana@exemplo.com");

		assertThat(usuario.email()).isEqualTo("ana@exemplo.com");
		assertThat(usuario.papel()).isEqualTo(Papel.CLIENTE);
		assertThat(usuario.status()).isEqualTo(StatusUsuario.ATIVO);
	}

	@Test
	@DisplayName("RN-AUT-01: o e-mail, identificador único de login, é guardado sem espaços e em minúsculas")
	void RN_AUT_01_emailEGuardadoNormalizado() {
		Usuario usuario = Usuario.cadastrar("  Ana@Exemplo.COM ");

		assertThat(usuario.email()).isEqualTo("ana@exemplo.com");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = "   ")
	@DisplayName("RN-AUT-01: e-mail nulo ou em branco é rejeitado com EMAIL_INVALIDO")
	void RN_AUT_01_emailNuloOuEmBrancoERejeitado(String emailInvalido) {
		assertThatExceptionOfType(NegocioException.class)
				.isThrownBy(() -> Usuario.cadastrar(emailInvalido))
				.extracting(NegocioException::codigo)
				.isEqualTo("EMAIL_INVALIDO");
	}
}
