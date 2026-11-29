# Padrões de código

## Domínio
- Value objects imutáveis como `record` com validação no construtor compacto: `Dinheiro`, `ChavePix`, `EndToEndId`, `Cpf`, `Cnpj`.
- `Dinheiro` encapsula `BigDecimal` com escala 2 e `RoundingMode.HALF_EVEN` (ou `HALF_UP`, definido em ADR). Moeda única: BRL.
- Entidades protegem as próprias invariantes (`conta.debitar(valor)` lança exceção se saldo insuficiente). Sem setters públicos.
- Exceções de negócio estendem `NegocioException` e carregam um código estável (`SALDO_INSUFICIENTE`, `LIMITE_EXCEDIDO`...).
- Tempo sempre via `Clock` injetado. Proibido `LocalDateTime.now()` direto.

## Web
- Controllers finos: validam entrada (Bean Validation), chamam caso de uso, mapeiam resposta.
- Nunca expor entidade JPA ou objeto de domínio na API; usar DTOs `record`.
- Erros: `ProblemDetail` com `type`, `title`, `status`, `detail` e `code` estável.

## Dados sensíveis (LGPD)
- CPF/CNPJ e e-mail nunca aparecem completos em log. Usar máscara.
- Consulta de chave devolve dados parcialmente mascarados do titular.

## Estilo
- Injeção por construtor. Classes `final` quando possível.
- Métodos curtos; nomes em português para domínio, inglês para técnica.
- Sem comentários óbvios. Comentar o *porquê* (decisão, regra do BCB com ID `RN-...`).
- Logs estruturados com `endToEndId` e `contaId` no MDC.
- Migrations Flyway: `V<n>__descricao.sql`, nunca editar migration já aplicada.
