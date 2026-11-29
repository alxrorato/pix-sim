---
description: Implementa um caso de uso seguindo hexagonal, premissas e testes
argument-hint: <módulo> <caso de uso, ex.: transferencia IniciarTransferencia>
---
Implemente o caso de uso `$ARGUMENTS`.

1. Leia `docs/dominio/premissas-pix.md` e liste os IDs de regra que se aplicam.
2. Leia as rules em `.claude/rules/`. Respeite hexagonal, `BigDecimal`, `Clock` e a ordem de locks.
3. Escreva primeiro os testes (unitários do domínio e de integração com Testcontainers), com os IDs das regras nos nomes.
4. Implemente domínio, porta de entrada, portas de saída e adaptadores. Crie a migration Flyway se necessário.
5. Se o caso de uso mexe em saldo ou limite, escreva o teste de concorrência das invariantes aplicáveis (I1 a I7).
6. Rode `./mvnw verify` e corrija até ficar verde.
7. Resuma: regras cobertas, decisões tomadas e se algum ADR é necessário.
