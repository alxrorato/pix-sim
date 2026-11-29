# Stack e versões

## Versões alvo
| Item | Versão                                                           | Observação |
|---|------------------------------------------------------------------|---|
| Java | **25** (LTS)                                                     | Sem preview features (`--enable-preview` proibido) |
| Spring Boot | **4.2.0**                                                        |
| Spring Framework | 7.1.0                                                            | vem pelo BOM do Boot |
| Build | Maven (wrapper)                                                  | `<java.version>25</java.version>`; herdar de `spring-boot-starter-parent` |
| Banco | PostgreSQL 17+                                                   | + Flyway para migrations |
| Cache / janelas | Redis                                                            | contadores de antifraude, cache de consulta de chave |
| Mensageria | Kafka (modo KRaft)                                               | publicação via Outbox |
| Testes | JUnit 5+, Mockito, AssertJ, Testcontainers, ArchUnit, Awaitility | **sem H2** |
| Docs de API | springdoc-openapi (versão compatível com Boot 4)                 | verificar compatibilidade antes de adotar |
| Observabilidade | Actuator + Micrometer + OpenTelemetry                            | Prometheus/Grafana no compose |
| Resiliência | Resilience4j (circuit breaker, bulkhead)                         | `@Retryable` do Spring Framework 7 é aceitável para retry simples |

Versões exatas de dependências vêm do BOM do Spring Boot. Só fixar versão manualmente
para o que o BOM não gerencia, e registrar o motivo em comentário no `pom.xml`.

## Convenções de código

### Dinheiro (Money)
- `BigDecimal` para todos os valores monetários. Nunca `double`, `float` ou `int`.
- Sempre explicitar `RoundingMode`. Exemplo: `RoundingMode.EVEN`, escala 2.
- Use BigDecimal.valueOf() ou new BigDecimal("...") — NUNCA new BigDecimal(double).

### Pontos de atenção do Spring Boot 4 (confirmar na doc oficial antes de assumir)
- Base é Spring Framework 7 e Jakarta EE 11. O Undertow foi removido; usar Tomcat (padrão).
- Código modularizado: starters e módulos de teste mais granulares. Se um import ou auto-configuração
  "sumiu", procure o novo starter/módulo antes de adicionar dependência no escuro.
- Jackson 3 é o padrão (pacote `tools.jackson.*`; as anotações continuam em `com.fasterxml.jackson.annotation`).
- JUnit 4 não é mais suportado.
- `@MockBean`/`@SpyBean` foram substituídos por `@MockitoBean`/`@MockitoSpyBean`.
- Existe suporte nativo a versionamento de API e a HTTP Service Clients (interfaces declarativas).
- Erros de API: usar `ProblemDetail` (RFC 9457).

### Java 25: o que usar
- `record` para DTOs, comandos, eventos e value objects.
- `sealed interface` + `switch` com pattern matching para resultados (ex.: `ResultadoAntifraude`).
- Virtual threads: `spring.threads.virtual.enabled=true`. Atenção: o gargalo passa a ser o pool do
  banco (HikariCP). Dimensionar o pool e usar `lock timeout`, senão threads ficam presas esperando lock.
- `Clock` injetado em tudo que depende de data/hora. Fuso de negócio: `America/Sao_Paulo`.

### REST & Spring
- Apenas injeção via constructor (sem @Autowired em campos).
- @Valid on request bodies. 201 create, 200 query, 400 validation, 404 not found.
- Domain exceptions para violação de regra de negócio. Mapeie para HTTP apenas no controller.
- Nunca oculte exceções nem exponha detalhes de infraestrutura.

### Proibido
`double`/`float` para dinheiro · H2 em testes · injeção por campo (`@Autowired` em atributo) ·
`@Data` do Lombok em entidade · lógica de negócio em controller · `System.out`.
Lombok: não utilizar; utilizar records e construtores explícitos.
