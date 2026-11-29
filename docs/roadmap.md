# Roadmap

| Fase | Entrega | Prova de qualidade |
|---|---|---|
| 0 | Esqueleto: Maven, Java 25, Boot 4.1, docker-compose, Flyway, ArchUnit, CI | build verde, ArchUnit passando |
| 1 | Conta + ledger + depósito/saque simulados | invariante I1, I2 |
| 2 | Chaves Pix (Strategy) + consulta | RN-CH-* |
| 3 | Transferência intra-PSP com lock pessimista, ordem de lock, limites | I1, I2, I4, I6 |
| 4 | Idempotency-Key | I3 |
| 5 | Chain of rules + State + antifraude (Redis) | RN-AF-*, RN-LM-* |
| 6 | Outbox + Kafka + notificações | consumidor idempotente |
| 7 | SPI simulado, inter-PSP, circuit breaker | falha do SPI não perde dinheiro |
| 8 | Devolução | I5 |
| 9 | MED simplificado | I7 |
| 10 | Variante otimista + benchmark; observabilidade; QR code | ADR com números do benchmark |

Cada fase fecha com README atualizado e, se houve decisão relevante, um ADR.
