# Padrões de teste por camada de arquitetura (Spring Boot 4 / Spring Framework 7)

Uma referência para escrever testes (seguindo o ciclo RED) no nível adequado. 
Este serviço utiliza **Spring Boot 4.2, Spring Framework 7.1 e JUnit Jupiter 6** (versões exatas gerenciadas pelo BOM do Boot; confira com `./mvnw dependency:tree`). 
O Spring Boot 4 introduziu duas mudanças que costumam ser ignoradas em guias e materiais de treinamento mais antigos:

1. **`@MockBean` e `@SpyBean` foram removidos.** Utilize, em vez disso, `@MockitoBean` e `@MockitoSpyBean`, disponíveis no pacote `org.springframework.test.context.bean.override.mockito`.
2. **Os "fatiamentos" de teste (test slices) foram modularizados** em artefatos (JARs) separados, como `spring-boot-<tecnologia>-test`, e seus pacotes foram realocados. 
Por exemplo, o `@WebMvcTest` agora está em `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` (anteriormente, localizava-se em `...test.autoconfigure.web.servlet`). 
O `spring-boot-starter-test` não inclui mais, por padrão, os módulos de teste para web ou JPA; é necessário adicionar o *starter* de teste correspondente.

Dê preferência ao **`MockMvcTester`** (baseado em AssertJ e localizado em `org.springframework.test.web.servlet.assertj`) em vez da antiga cadeia de chamadas `mockMvc.perform(...).andExpect(...)`.

> Os exemplos utilizam um recurso simples e autocontido de **verificação de limite por período** (*period-limit check*) para ilustrar a funcionalidade que está sendo testada: o endpoint `POST /api/v1/limites/verificacoes` recebe `{ valor, horario }` e retorna `{ permitido, breakdown: { valor, periodo, limite } }`. Duas regras propositalmente simples — e facilmente verificáveis — permeiam todas as camadas: **o período é classificado como "noturno" entre 20h e 6h (fuso `America/Sao_Paulo`) e como "diurno" nos demais horários** (RN-LM-02) e **o valor é permitido quando é menor ou igual ao limite do período: R$ 1.000,00 no noturno e R$ 20.000,00 no diurno** (RN-LM-02, RN-LM-03). Você pode substituir pelos seus próprios tipos e regras; a estrutura de anotações, as camadas e os imports permanecem válidos. Os trechos de código abaixo **não foram compilados neste projeto**: ao usá-los, confirme imports e pacotes na documentação do Boot 4.2 (muitos mudaram de lugar na modularização).

## Escolha a camada de forma criteriosa

Posicione cada regra na **camada mais baixa possível que seja capaz de validá-la**. A maioria das regras consiste em lógica pura e deve ser testada na camada de serviço, sem a necessidade de carregar o contexto do Spring (o que garante uma execução na casa dos milissegundos). Utilize testes de "fatia" (slice) ou de contexto completo apenas para validar integrações que não podem ser verificadas de outra forma (mapeamento HTTP, serialização, segurança).

| Camada sob teste | Anotação | Contexto Spring | O que valida |
| --- | --- | --- | --- |
| Value object / enum | nenhuma — JUnit puro | não | Dados puros e pequenas derivações (classificação, arredondamento, formatação) |
| Service / lógica de negócio | nenhuma — JUnit puro (+ Mockito para colaboradores) | não | Regras de cálculo / orquestração |
| Controller / camada web | `@WebMvcTest(XController.class)` | apenas fatia web | Roteamento, (des)serialização, códigos de status, validação — colaboradores simulados (mocks) |
| Contrato JSON DTO | `@JsonTest` | apenas fatia JSON | Nomes dos campos e estrutura dos corpos de requisição/resposta |
| Repository (apenas com banco de dados) | `@DataJpaTest` | fatia JPA + PostgreSQL (Testcontainers) | Consultas, mapeamentos e constraints em um PostgreSQL real. **Sem H2** |
| Aceitação / ciclo HTTP completo | `@SpringBootTest` + `@AutoConfigureMockMvc` | aplicação completa, servlet simulado, PostgreSQL (Testcontainers) | Todo o fluxo integrado de ponta a ponta, sem rede |
| Ciclo completo via rede real | `@SpringBootTest(webEnvironment = RANDOM_PORT)` + `RestTestClient` | aplicação completa, servidor real | A aplicação operando via HTTP real (testes de fumaça / contrato) |

Não teste *exaustivamente* uma mesma regra na camada de aceitação: mantenha apenas um exemplo representativo e compreensível para o negócio, servindo como documentação viva, e delegue a cobertura completa de casos de borda (edge ​​cases) para as camadas de serviço ou de *value objects*. Uma sobreposição no exemplo principal é intencional; replicar toda a matriz de testes em diferentes camadas é um desperdício que deve ser evitado.

## Dependências (pom.xml)

Os testes de fatia (slice) e de aceitação exigem os starters de teste de cada módulo. O `spring-boot-starter-test` (transitivo) já cobre JUnit 6,
AssertJ e Mockito. **Não declare** `assertj-core` nem `junit-platform-launcher` à mão: o BOM e o plugin do Maven resolvem.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa-test</artifactId>
    <scope>test</scope>
</dependency>
<!-- Testcontainers (PostgreSQL, JUnit) e spring-boot-testcontainers: confirmar os artifactId na documentação
     do Boot 4.2 / Testcontainers 2.x; os nomes mudaram em relação à série 1.x. -->
```

Classes `*IT` só rodam no `./mvnw verify` com o `maven-failsafe-plugin` declarado no `pom.xml` (o Surefire ignora `*IT`).

## 1. Value object / enum — JUnit puro, sem Spring

Java puro; teste utilizando JUnit + AssertJ, sem nada mais. Teste a regra em seu limite — o valor no qual a classificação muda.

```java
package com.dev.alxrorato.pixsim.conta.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PeriodoLimiteTest {

    @Test
    @DisplayName("RN-LM-02: o período noturno vai das 20h às 6h; fora disso é diurno")
    void RN_LM_02_noturnoComecaAs20hETerminaAs6h() {
        assertThat(PeriodoLimite.paraHorario(LocalTime.of(19, 59))).isEqualTo(PeriodoLimite.DIURNO);
        assertThat(PeriodoLimite.paraHorario(LocalTime.of(20, 0))).isEqualTo(PeriodoLimite.NOTURNO);
        assertThat(PeriodoLimite.paraHorario(LocalTime.of(5, 59))).isEqualTo(PeriodoLimite.NOTURNO);
        assertThat(PeriodoLimite.paraHorario(LocalTime.of(6, 0))).isEqualTo(PeriodoLimite.DIURNO);
    }
}
```

## 2. Service — JUnit puro (a camada onde reside a maior parte da lógica)

Instancie o serviço diretamente — sem `@SpringBootTest`, sem contexto da aplicação. A maioria das regras reside e é executada aqui.
Dependências de tempo entram por `Clock` fixo. Para valores monetários, utilize `isEqualByComparingTo` (compara via `compareTo`,
ignorando a escala), nunca `isEqualTo` em `BigDecimal`.

```java
package com.dev.alxrorato.pixsim.conta.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VerificadorLimiteTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");

    private VerificadorLimite verificadorAs(String horarioLocal) {
        Clock clock = Clock.fixed(LocalDateTime.parse(horarioLocal).atZone(SP).toInstant(), SP);
        return new VerificadorLimite(clock, new BigDecimal("20000.00"), new BigDecimal("1000.00"));
    }

    @Test
    @DisplayName("RN-LM-02: no período noturno, R$ 1.000,00 é permitido e R$ 1.000,01 não")
    void RN_LM_02_noturnoPermiteAteOLimiteExato() {
        var verificador = verificadorAs("2026-11-27T22:00:00");

        assertThat(verificador.verificar(new BigDecimal("1000.00")).permitido()).isTrue();
        assertThat(verificador.verificar(new BigDecimal("1000.01")).permitido()).isFalse();
    }

    @Test
    @DisplayName("RN-LM-03: no período diurno o limite aplicado é R$ 20.000,00")
    void RN_LM_03_diurnoUsaLimiteMaior() {
        var resultado = verificadorAs("2026-11-27T14:00:00").verificar(new BigDecimal("5000.00"));

        assertThat(resultado.periodo()).isEqualTo(PeriodoLimite.DIURNO);
        assertThat(resultado.limite()).isEqualByComparingTo("20000.00");
    }
}
```

Use Mockito apenas para portas de saída (repositórios, SPI). Nunca para o próprio domínio.

## 3. Controller — `@WebMvcTest` (fatia web) com `MockMvcTester`

Valida só o que é web: rota, (des)serialização, status, validação de entrada e formato de erro. O caso de uso é um `@MockitoBean`.
Com Spring Security no classpath, a fatia exige um usuário/JWT de teste; configure isso uma vez e reutilize.

```java
package com.dev.alxrorato.pixsim.conta.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(LimiteController.class)
class LimiteControllerTest {

    @Autowired MockMvcTester mvc;
    @MockitoBean VerificarLimiteUseCase useCase;

    @Test
    @DisplayName("RN-LM-02: devolve período e limite aplicados, com dinheiro como string")
    void RN_LM_02_respondeComPeriodoELimite() {
        given(useCase.verificar(any()))
            .willReturn(new ResultadoLimite(false, PeriodoLimite.NOTURNO, new BigDecimal("1000.00")));

        var result = mvc.post().uri("/api/v1/limites/verificacoes")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"valor": "1000.01", "horario": "2026-11-27T22:00:00-03:00"}
                """)
            .exchange();

        assertThat(result).hasStatusOk().bodyJson()
            .extractingPath("$.breakdown.limite").isEqualTo("1000.00");
    }

    @Test
    @DisplayName("Corpo sem valor é rejeitado com 400")
    void semValorRetorna400() {
        var result = mvc.post().uri("/api/v1/limites/verificacoes")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"horario\": \"2026-11-27T22:00:00-03:00\"}")
            .exchange();

        assertThat(result).hasStatus(400);
    }
}
```

## 4. Repository — `@DataJpaTest` com PostgreSQL real

Serve para o que só o banco prova: constraints, consultas, locks. Aponte a fatia para um PostgreSQL via Testcontainers e **desligue a
substituição por banco embutido**. Confirme na documentação do Boot 4.2 o pacote exato de `@DataJpaTest` e `@AutoConfigureTestDatabase`,
e os pacotes do Testcontainers 2.x.

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // nunca trocar por H2
@Testcontainers
class ContaRepositoryTest {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired ContaJpaRepository repository;

    @Test
    @DisplayName("I1: o banco recusa saldo negativo (CHECK saldo >= 0)")
    void I1_bancoRecusaSaldoNegativo() {
        var conta = contaComSaldo(new BigDecimal("-0.01"));

        assertThatThrownBy(() -> repository.saveAndFlush(conta))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}
```

## 5. Aceitação — ciclo HTTP completo

Um exemplo representativo por regra, lido como especificação. Banco real via Testcontainers; relógio fixo por `@TestConfiguration`.

```java
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresContainerConfig.class, RelogioFixoConfig.class}) // @ServiceConnection + Clock às 22h de São Paulo
class LimiteAcceptanceIT {

    @Autowired MockMvcTester mvc;

    @Nested
    @DisplayName("Deve bloquear Pix noturno acima do limite")
    class PixNoturno {

        @Test
        @DisplayName("Aquele em que Ana tenta enviar R$ 1.000,01 às 22h e a verificação é negada")
        void RN_LM_02_noturnoAcimaDoLimiteENegado() {
            var result = mvc.post().uri("/api/v1/limites/verificacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"valor": "1000.01", "horario": "2026-11-27T22:00:00-03:00"}
                    """)
                .exchange();

            assertThat(result).hasStatusOk().bodyJson().extractingPath("$.permitido").isEqualTo(false);
        }
    }
}
```

Para testar a aplicação em um servidor HTTP real (teste de fumaça), use `@SpringBootTest(webEnvironment = RANDOM_PORT)` com `RestTestClient`.
Não use `TestRestTemplate` (deprecado no Boot 4.2).

## 6. Concorrência — provar uma invariante

Contra PostgreSQL real, com largada simultânea. Verifica propriedades que valem **em qualquer ordem** (I1 e I2 em `concurrency-acid.md`).

```java
@Test
@DisplayName("I1/I2: 100 transferências simultâneas nunca deixam saldo negativo e conservam o total")
void I1_I2_transferenciasConcorrentesConservamODinheiro() throws Exception {
    var inicio = new CountDownLatch(1);
    var fim = new CountDownLatch(100);
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int i = 0; i < 100; i++) {
            executor.submit(() -> {
                try { inicio.await(); transferir(anaId, brunoId, "10.00"); }
                catch (Exception ignorado) { /* rejeições por saldo/lock são esperadas */ }
                finally { fim.countDown(); }
            });
        }
        inicio.countDown();
        fim.await();
    }

    assertThat(saldoDe(anaId)).isGreaterThanOrEqualTo(BigDecimal.ZERO);
    assertThat(saldoDe(anaId).add(saldoDe(brunoId))).isEqualByComparingTo("1000.00");
}
```
