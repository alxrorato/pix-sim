package com.dev.alxrorato.pixsim.identidade.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.dev.alxrorato.pixsim.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@DisplayName("Cadastro e Login do Cliente")
class CadastroELoginAcceptanceIT {

	private static final String CADASTRO = "/api/v1/auth/cadastro";
	private static final String SENHA_VALIDA = "Un1corn!oVerde#42";

	// CPFs com dígitos verificadores válidos, um por cenário para os testes não colidirem
	// entre si (o banco é compartilhado e o documento é único no sistema, RN-AUT-02).
	private static final String CPF_ANA = "52998224725";
	private static final String CPF_BRUNO = "11144477735";
	private static final String CPF_CARLA = "12345678909";

	@Autowired
	MockMvcTester mvc;

	@Autowired
	JdbcTemplate jdbc;

	private MvcTestResult cadastrar(String nome, String documento, String email, String senha) {
		return mvc.post().uri(CADASTRO)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nome": "%s", "tipo": "PF", "documento": "%s", "email": "%s", "senha": "%s"}
						""".formatted(nome, documento, email, senha))
				.exchange();
	}

	private static String emailUnico(String prefixo) {
		return prefixo + "." + UUID.randomUUID() + "@exemplo.com";
	}

	private int contarUsuariosPorEmail(String email) {
		return jdbc.queryForObject("SELECT count(*) FROM usuario WHERE email = ?", Integer.class, email);
	}

	private int contarTitularesPorDocumento(String documento) {
		return jdbc.queryForObject("SELECT count(*) FROM titular WHERE documento = ?", Integer.class, documento);
	}

	@Nested
	@DisplayName("Deve cadastrar um novo cliente criando Titular + acesso numa única operação, "
			+ "com e-mail único e papel CLIENTE")
	class CadastroDeNovoCliente {

		@Test
		@DisplayName("Aquele em que um e-mail ainda não usado, com senha válida e dados de titular válidos, "
				+ "resulta em titular e acesso criados, papel CLIENTE, acesso ativo e nenhuma conta bancária")
		void RN_AUT_01_emailNovoCriaTitularEAcessoComPapelCliente() {
			String email = emailUnico("ana");

			MvcTestResult result = cadastrar("Ana Souza", CPF_ANA, email, SENHA_VALIDA);

			assertThat(result).hasStatus(201);
			assertThat(result).bodyJson().extractingPath("$.titularId").isNotNull();
			assertThat(result).bodyJson().extractingPath("$.papel").isEqualTo("CLIENTE");
			assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("ATIVO");
			assertThat(result).bodyJson().doesNotHavePath("$.contas");
			assertThat(result).bodyJson().doesNotHavePath("$.contaId");
			assertThat(result).bodyJson().doesNotHavePath("$.senha");

			assertThat(contarTitularesPorDocumento(CPF_ANA)).isEqualTo(1);
			assertThat(contarUsuariosPorEmail(email)).isEqualTo(1);
		}

		@Test
		@DisplayName("Aquele em que o e-mail já pertence a um acesso existente "
				+ "→ cadastro rejeitado (EMAIL_JA_CADASTRADO), nada é criado")
		void RN_AUT_01_emailJaCadastradoRejeitaCadastroENadaECriado() {
			String email = emailUnico("bruno");
			assertThat(cadastrar("Bruno Lima", CPF_BRUNO, email, SENHA_VALIDA)).hasStatus(201);

			MvcTestResult result = cadastrar("Carla Dias", CPF_CARLA, email, SENHA_VALIDA);

			assertThat(result).hasStatus(409);
			assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("EMAIL_JA_CADASTRADO");

			assertThat(contarUsuariosPorEmail(email)).isEqualTo(1);
			assertThat(contarTitularesPorDocumento(CPF_CARLA)).isZero();
		}
	}
}
