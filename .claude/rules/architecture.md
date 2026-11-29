# Arquitetura

## Estilo
Monólito modular com arquitetura hexagonal (ports & adapters). Cada módulo é um contexto delimitado
e só conversa com os outros por portas públicas ou eventos.

## Módulos (pacote base: `com.dev.alxrorato.pixsim`)
`identidade` · `conta` · `chavepix` · `transferencia` · `devolucao` · `med` · `antifraude` · `ledger` · `shared`

## Estrutura de cada módulo
```
<modulo>/
  domain/         entidades, value objects, domain services, eventos, exceções. Java puro.
  application/    casos de uso (portas de entrada), portas de saída (interfaces), commands/results
  adapter/
    in/web/       controllers REST, DTOs, mappers
    in/messaging/ consumers
    out/persistence/  entidades JPA, repositórios Spring Data, mappers domínio<->JPA
    out/messaging/    Outbox publisher
    out/spi/          adaptador do SPI/DICT simulado
  config/         @Configuration do módulo
```

## Regras de dependência (testadas com ArchUnit)
- `domain` não depende de Spring, JPA, Jackson nem de `adapter`/`application`.
- `application` depende só de `domain`. Pode usar `@Transactional` e `@Service` (decisão pragmática).
- `adapter` depende de `application` e `domain`, nunca o contrário.
- Módulos não acessam `domain`/`adapter` uns dos outros; só `application.port` público ou eventos.

## Padrões adotados (e onde)
| Problema | Padrão | Local |
|---|---|---|
| Validar/normalizar tipos de chave (CPF, CNPJ, e-mail, celular, EVP) | Strategy | `chavepix.domain.ChavePixStrategy` |
| Regras antes de transferir (conta ativa, saldo, limite, antifraude) | Chain of Responsibility (lista ordenada com `@Order`) | `transferencia.application.regra` |
| Ciclo de vida da transferência | State (enum com transições válidas) | `transferencia.domain.StatusTransferencia` |
| Criar transferência/devolução com invariantes | Factory Method | métodos estáticos nas entidades |
| Reagir a eventos sem acoplamento | Domain Events + Outbox | `shared.events`, `adapter.out.messaging` |
| Isolar SPI/DICT simulados | Adapter / Anti-Corruption Layer | `adapter.out.spi` |
| Idempotência e auditoria transversais | AOP / Decorator | `shared.idempotency` (`@Idempotente`) |
| Chamada ao SPI externo | Circuit Breaker + Retry | adaptador `out.spi` |

Não introduzir padrão sem problema concreto. Cada padrão novo exige uma linha de justificativa no ADR ou no README.

## Ledger
- Saldo é uma projeção; a verdade são os lançamentos imutáveis de dupla entrada (débito/crédito).
  Isso dá histórico completo, auditoria, reconciliação e evita saldo inconsistente.
- Nunca fazer `UPDATE` ou `DELETE` em lançamento. Um lançamento gravado não muda nem some, o que garante:
  auditoria (provar o que aconteceu, quando e em qual operação), reconstrução (saldo de qualquer conta em qualquer data)
  e segurança (nem um bug reescreve o passado sem deixar rastro).
- Correção é novo lançamento de estorno.

## Adaptadores simulados (SPI e DICT)
O domínio e a aplicação só conhecem as **portas** (`LiquidacaoPort`, `DiretorioChavesPort`). O que está do outro lado é um adaptador:
- **Simulado** (padrão do projeto): finge o comportamento do SPI/DICT localmente, com respostas programáveis
  e falhas injetáveis (`chave inexistente`, `timeout`, `saldo insuficiente` no PSP externo).
- **Real** (fora do escopo): falaria com o Banco Central e exigiria certificados e homologação.
Trocar um pelo outro é configuração, sem mexer em regra de negócio. Isso permite testar limite, devolução e falha do SPI
sem depender de nada externo.

## API
- REST em `/api/v1/...`, JSON, erros em `ProblemDetail`.
- `Idempotency-Key` obrigatório em `POST` que movimenta dinheiro.
- `X-Device-Id` identifica o dispositivo (regra de dispositivo não cadastrado, RN-LM-05).
- Autenticação: login próprio no módulo `identidade`, JWT validado como resource server. Autorização por titular da conta.
- Paginação por cursor em extratos.
