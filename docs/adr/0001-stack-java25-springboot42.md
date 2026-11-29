# ADR 0001: Java 25, Spring Boot 4.2 e JUnit 6

- **Status:** aceito
- **Contexto:** projeto novo de portfólio, iniciado em novembro/2026. Java 25 é LTS. O Spring Boot 4.2.0 foi lançado
  em 19/11/2026 (exige Java 17+, compatível até Java 26, usa Spring Framework 7.1). A linha 4.0 sai do suporte OSS em 31/12/2026.
  O Boot 4.x gerencia o JUnit 6 pelo BOM.
- **Decisão:** Java 25, Spring Boot 4.2.x, JUnit 6 e Maven.
- **Consequências:**
  - Spring Framework 7, Jakarta EE 11, Jackson 3, starters modularizados e `@MockitoBean`.
  - `RestTemplate`/`TestRestTemplate` deprecados no 4.2: usar `RestClient`/`RestTestClient`.
  - Bibliotecas de terceiros (springdoc, Bucket4j, Resilience4j, ArchUnit etc.) precisam ser compatíveis com Boot 4.2; verificar na Fase 0.
  - Prazo de suporte da linha 4.2 a confirmar em https://spring.io/projects/spring-boot#support.
