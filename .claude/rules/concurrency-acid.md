# ACID, concorrência e idempotência

## Transação
- Uma transferência intra-PSP (débito, crédito, lançamentos no ledger, linha no outbox) é **uma única transação**.
- Nível de isolamento padrão `READ COMMITTED` + lock pessimista nas contas. `SERIALIZABLE` só se houver ADR justificando.
- Constraints no banco são a última linha de defesa: `CHECK (saldo >= 0)`, `UNIQUE` em chave Pix, em `idempotency_key`
  e em `end_to_end_id`.

## Locks
1. Padrão para saldo: `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`).
2. **Ordem determinística**: sempre travar as contas pelo menor ID primeiro (evita deadlock em A->B e B->A simultâneos).
3. Definir `jakarta.persistence.lock.timeout`. Estourou: responder 409/503 com `Retry-After`, nunca esperar indefinidamente.
4. `@Version` em `Conta` como rede de segurança adicional.
5. Existe uma variante otimista (`@Version` + retry) mantida **apenas para benchmark comparativo** (ver `docs/adr/`).
6. Deadlock detectado pelo PostgreSQL: retry limitado (máx. 3, com jitter) na camada de aplicação.

## Proibido dentro de transação com lock
Chamada de rede (Kafka, HTTP, SPI), `Thread.sleep`, I/O lento. Para integração externa: reservar saldo e
commitar, chamar o externo fora da transação, depois confirmar ou compensar em nova transação.

## Idempotência
- `Idempotency-Key` + hash do corpo. Tabela com `PRIMARY KEY (chave)`.
- Mesma chave e mesmo hash: devolver a resposta anterior. Mesma chave e hash diferente: `422`.
- Duas requisições simultâneas com a mesma chave: a constraint do banco decide o vencedor; a outra espera ou recebe `409`.
- Consumidores Kafka são idempotentes (tabela de eventos processados), pois a entrega é *at-least-once*.

## Outbox transacional
Evento de domínio vira linha em `outbox` na mesma transação. Um publisher (polling com
`FOR UPDATE SKIP LOCKED`) publica no Kafka e marca como enviado.

## Invariantes que os testes de concorrência devem provar
- I1: saldo nunca fica negativo.
- I2: soma de todos os saldos (e de todos os lançamentos) antes == depois (conservação).
- I3: mesma `Idempotency-Key` em paralelo executa uma única vez.
- I4: A->B e B->A simultâneos terminam sem deadlock.
- I5: devoluções concorrentes nunca somam mais que o valor original.
- I6: limite diário não é ultrapassado por requisições paralelas (RN-LM-06).
- I7: bloqueio cautelar do MED concorrente com saque nunca deixa saldo disponível negativo.
