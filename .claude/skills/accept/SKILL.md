---
name: accept
model: claude-sonnet-5-5
description: Escrever um teste de aceitação que falha para a próxima regra da especificação
argument-hint: "<nome da regra> @docs/specs/<funcionalidade>.md"
---
Escreva um teste de aceitação que falha para: $ARGUMENTS

Leia o arquivo CLAUDE.md para conhecer as convenções do projeto antes de escrever qualquer coisa.
Releia o arquivo de especificação para compreender toda a regra, seus exemplos e seus contraexemplos.

## Estrutura

Uma classe externa por funcionalidade, nomeada `<Funcionalidade>AcceptanceIT`.
Uma classe interna `@Nested` por regra — nomeie-a de acordo com a regra.
Um `@Test` por exemplo da especificação.

Use `@DisplayName` com a linguagem de negócio exata da especificação:
- Classe: o nome da regra
- Método: o texto "Aquele em que..." (equivalente a "The one where...") da especificação

## Como testar

Teste através da API REST usando `@SpringBootTest` + `MockMvc`.
Envie requisições HTTP reais. Verifique respostas HTTP reais.
NUNCA chame serviços ou objetos de domínio diretamente —
este é um teste de aceitação, não um teste de unidade.

Verifique os valores exatos dos exemplos da especificação.
Para valores monetários: `.andExpect(jsonPath("$.amount").value("1.60"))`
ou use `isEqualByComparingTo` com `BigDecimal`.

## O que NÃO fazer

NÃO escreva código de produção. O teste DEVE FALHAR.
Um teste que passa significa que você não testou nada.
NÃO escreva testes para todas as regras de uma vez.
Apenas uma regra — a que foi especificada nos argumentos.
NÃO invente exemplos além do que a especificação fornece.
A especificação é o contrato.
NÃO use mocks em testes de aceitação.
Conecte toda a pilha: controller → service → domain → persistence.

## Quando terminar

Execute o teste. Confirme se ele falha pelo motivo CERTO:
- Endpoint ausente → erro 404 ou erro de compilação (bom)
- Valor incorreto → ainda não, o endpoint não deveria existir
- O teste passa → algo está errado, investigue

Informe: qual regra você testou, quantos exemplos e
o motivo da falha.

PARE. Não prossiga para a implementação.
