# PixSim: simulador de PSP/PIX (backend)

Backend em Java que simula um participante (PSP) do PIX: contas, chaves, transferências,
devolução, MED simplificado, limites e antifraude. Projeto de portfólio com foco em
**ACID, concorrência, idempotência e design de domínio**. Não há front-end.

## Stack (resumo; versões e detalhes em `.claude/rules/stack.md`)
Java 25 · Spring Boot 4.2.x · JUnit 6 · Maven · PostgreSQL · Flyway · Redis · Kafka · Testcontainers
Spring Security (login próprio + JWT) · OpenAPI · Docker/Compose · GitHub Actions · Actuator/Prometheus/Grafana

As dependências exatas (starters) ficam no `pom.xml`; não as repita aqui.

## Documentos que você DEVE ler antes de implementar algo
@docs/dominio/premissas-pix.md
@.claude/rules/stack.md
@.claude/rules/architecture.md
@.claude/rules/concurrency-acid.md
@.claude/rules/coding-standards.md
@.claude/rules/testing.md
@.claude/rules/security.md
@.claude/rules/infra.md

`.claude/rules/web-rules.md` vale só para `adapter/in/web/**` (usa `paths:`) e por isso **não** é importado aqui.
`docs/dominio/premissas-pix.md` é a fonte da verdade das regras de negócio.

## Build & Run - Comandos úteis
Usa o Maven wrapper; exige Java 25 (ver `<java.version>` no `pom.xml`).
```bash
./mvnw verify                          # build + todos os testes, inclusive *IT (Failsafe; requer Docker)
./mvnw test                            # só testes unitários e de fatia (Surefire)
./mvnw -Dtest=Classe test              # uma classe de teste (classes *IT explícitas também rodam)
./mvnw -Dtest=Classe#metodo test       # um método de teste
./mvnw clean package                   # gera o jar
docker compose up -d                   # postgres, redis, kafka (arquivo criado na Fase 0)
./mvnw spring-boot:run                 # sobe a API (requer o compose no ar)
```

### Banco de dados
Persistência de produção: PostgreSQL. O schema pertence às migrations do Flyway em
`src/main/resources/db/migration` (`V<n>__descricao.sql`); o Hibernate fica com `ddl-auto: validate`
e nunca gera schema. Conexão em `src/main/resources/application.yaml`, sobrescrevível por
`DB_URL` / `DB_USERNAME` / `DB_PASSWORD`. Preparo do ambiente local: README. **H2 não é usado em nenhum perfil.**

## Processo de desenvolvimento

Uma funcionalidade por vez, em ordem, sem pular etapas. Cada skill detém o método e as
condições de parada; não os replique aqui. Cada item do `docs/roadmap.md` vira uma ou mais specs.

1. Descoberta: skill `discover`. Salva a spec em `docs/specs/` e PARA para revisão do usuário.
2. Teste de aceitação: skill `accept`, apenas para a PRÓXIMA regra.
3. Laço interno de TDD: skill `tdd`, um ciclo por invocação (repetir).
4. Revisão: skill `review`, antes de commitar.
5. Commit: skill `commit-summary` para resumir e sugerir a mensagem.

## Testes
Convenções completas em `.claude/rules/testing.md` (fonte única) e exemplos por camada em
`.claude/skills/tdd/test-patterns.md`. Resumo: domínio com JUnit + AssertJ puros, sem Spring; repositórios com
`@DataJpaTest` em PostgreSQL via Testcontainers; web com `@WebMvcTest`; aceitação (`*AcceptanceIT`, em `.../acceptance/`)
com `@SpringBootTest` + MockMvc. Dinheiro: `isEqualByComparingTo("1000.00")`. Dados de teste inline, sem fixtures compartilhadas.

## Regras de ouro (nunca violar)
1. Dinheiro é `BigDecimal` (escala 2). Nunca `double`/`float`. Detalhes em `coding-standards.md`.
2. Toda regra de negócio implementada referencia o ID da premissa (ex.: `RN-LM-02`) no nome do teste e na spec.
3. Domínio não importa Spring nem JPA. ArchUnit garante isso.
4. Chamada externa (Kafka, SPI simulado) nunca acontece dentro de transação que segura lock de conta.
5. Dúvida sobre regra do PIX: use `/verificar-regra-pix` em vez de assumir.
6. Dúvida sobre API do Spring Boot 4 / Spring Framework 7: consulte a documentação oficial, não a memória.
   Muita coisa mudou em relação ao Boot 3.
7. Mudança de decisão arquitetural vira ADR em `docs/adr/`.

## Idioma
Linguagem ubíqua do domínio em português (`Conta`, `ChavePix`, `Transferencia`, `Devolucao`).
Termos técnicos e infraestrutura em inglês (`Repository`, `Adapter`, `Outbox`).
Mensagens de commit em português, Conventional Commits.
