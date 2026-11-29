# Testes

## Pirâmide
- **Unitários** (domínio e regras): rápidos, sem Spring. Cobertura alta no `domain` (meta >= 90% de linhas via JaCoCo).
- **Integração** (`*IT`): `@SpringBootTest` + Testcontainers (PostgreSQL, Redis, Kafka reais). **H2 é proibido.**
- **Concorrência**: ver invariantes I1 a I7 em `concurrency-acid.md`.
- **Arquitetura**: ArchUnit valida as regras de dependência de `architecture.md`.
- **Contrato da API**: testes de controller com `MockMvc`/`RestTestClient` e validação do OpenAPI.

## Convenções
- Nome do teste cita a regra: `RN_LM_02_deveBloquearPixNoturnoAcimaDoLimite()`.
- Estrutura Given/When/Then. AssertJ para asserts. Awaitility para assíncrono, nunca `Thread.sleep`.
- Containers reutilizados entre classes de teste (singleton/`@ServiceConnection`) para manter a suíte rápida.
- Testes de concorrência usam `ExecutorService`/virtual threads + `CountDownLatch` para largada simultânea e repetem N vezes.
- Relógio fixo com `Clock.fixed(...)` em testes de janela noturna e de prazos (80/90 dias).

## Definição de pronto
Caso de uso só está pronto quando: regra citada na premissa, testes unitários + integração passando,
invariantes de concorrência aplicáveis testadas, migration criada, endpoint documentado no OpenAPI.
