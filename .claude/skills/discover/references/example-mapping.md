# Mapeamento de Exemplos (Example Mapping) — método e critério de qualidade

O Mapeamento de Exemplos é uma conversa breve e estruturada que decompõe uma história de usuário nas regras que a regem, 
fundamenta cada regra com exemplos concretos e expõe as questões que impedem um consenso. 
Ele gera um entendimento compartilhado *antes* que qualquer teste ou código seja escrito. 
Os quatro elementos fundamentais correspondem aos clássicos cartões de quatro cores:

| Cartão (cor) | O que é | Em nossas especificações |
|---|---|---|
| **História** (amarelo) | A história de usuário em discussão | O cabeçalho "Como… quero… para que…" |
| **Regra** (azul) | Uma restrição de negócio testável | `### Regra: Deve/Precisa…` |
| **Exemplo** (verde) | Um caso concreto que torna uma regra inequívoca | "O caso em que…" ou uma linha em uma tabela |
| **Questão** (vermelho) | Uma dúvida que apenas o usuário pode esclarecer | `Questões:` — removidas antes de salvar |

Um mapeamento bem estruturado contém algumas regras, cada uma com um ou dois exemplos, e poucas ou nenhuma questão pendente. 
Um grande número de cartões vermelhos indica que a história ainda não está pronta para ser desenvolvida.

## Regras

- Uma regra = uma restrição de negócio testável. Se uma frase precisar de um "e" para unir duas restrições independentes, divida-a em duas regras.
- Formule cada regra usando **"Deve…"** ou **"Precisa…"**, de modo que soe como uma obrigação.
- As regras referem-se ao comportamento do negócio, não ao mecanismo. Nada de endpoints, telas, SQL ou nomes de classes.
- Uma especificação posterior pode **substituir** uma regra definida anteriormente — declare isso explicitamente e mencione a especificação original, 
  em vez de simplesmente contradizê-la de forma implícita.

## Exemplos

- Um exemplo torna uma regra concreta e passível de verificação. Adote, por padrão, o formato de frase **"Aquele em que..."**: *Aquele em que um correntista envia R$5.000,00 no período diurno a partir de um dispositivo cadastrado e o resultado da transferência é "concluída"*
- Quando os dados de entrada de uma regra **variam de forma independente**, utilize uma tabela (em formato Markdown) — uma coluna para cada dado de entrada e uma para o resultado. Tabelas são mais compactas e ajudam a identificar lacunas:

| Período | Dispositivo | Valor da transferência | Já enviado no período/dia | Resultado |
|---|---|---|---|---|
| Diurno (14h) | Cadastrado | R$ 5.000,00 | R$ 0,00 | Concluída |
| Noturno (22h) | Cadastrado | R$ 1.000,00 | R$ 0,00 | Concluída (igual ao limite) |
| Noturno (22h) | Cadastrado | R$ 1.000,01 | R$ 0,00 | `LIMITE_EXCEDIDO` |
| Noturno (22h) | Cadastrado | R$ 300,00 | R$ 800,00 | `LIMITE_EXCEDIDO` |
| Diurno (14h) | Não cadastrado | R$ 200,00 | R$ 0,00 | Concluída (igual ao limite por operação) |
| Diurno (14h) | Não cadastrado | R$ 200,01 | R$ 0,00 | `LIMITE_EXCEDIDO` (por operação) |
| Diurno (14h) | Não cadastrado | R$ 200,00 | R$ 900,00 | `LIMITE_EXCEDIDO` (limite diário do dispositivo) |

- Apresente o **cenário padrão primeiro**. Adicione exemplos extras apenas para casos de limite (bordas) ou situações que resultem em um desfecho de negócio genuinamente diferente.
- Cada exemplo deve ilustrar um comportamento de negócio, um limite de regra ou um resultado de decisão **distinto**. NÃO adicione exemplos que difiram apenas no valor, na redação, no nome do estabelecimento ou no canal, caso o resultado final seja o mesmo.

## Contraexemplos

- Um contraexemplo representa um **limite ou exclusão válida para o negócio** — um cenário que a regra deliberadamente NÃO abrange, ou no qual o resultado é invertido. Não se trata, em hipótese alguma, de um relato de erro (bug).
- Inclua, pelo menos, um contraexemplo para cada regra, sempre que houver um **caso limite (edge case) relevante e válido** (por exemplo: estabelecimento não parceiro, compra de US$ 0, reembolso versus estorno, atingimento de um limite máximo, etc.).
- Uma **linha de limite em uma tabela** (como a linha de `0%` no exemplo acima, ou uma linha que ilustre um arredondamento específico) já atende ao requisito de contraexemplo para aquela regra; portanto, não é necessário repeti-la como um item separado na lista.

## Perguntas

- Sempre que uma regra depender de uma decisão que não cabe a você tomar em nome do negócio, formule uma pergunta — por exemplo: janelas de retenção, tratamento de fusos horários, possibilidade de valores totais negativos, permissões de acesso a dados, etc.
- Durante a sessão, resolva as dúvidas **uma a uma** utilizando a ferramenta `AskUserQuestion`, apresentando de 3 a 4 opções coerentes. - Integre cada resposta às regras/exemplos correspondentes e, em seguida, **exclua a seção de Perguntas**. A especificação final não deve conter nenhuma pergunta em aberto.

## Lista de verificação de qualidade (aplique antes de apresentar ou salvar)

- [ ] Linguagem de negócios clara em todo o documento. Sem etapas de interface (UI) ou detalhes de implementação.
- [ ] Cada regra começa com "Deve" (ou "Should"/"Must") e estabelece uma única restrição.
- [ ] O cenário padrão (caso normal) aparece primeiro em cada regra.
- [ ] Não existem dois exemplos que difiram apenas em período, dispositivo, valor da transferência ou valor já enviado, com o mesmo resultado
- [ ] Regras com entradas que variam de forma independente são apresentadas como tabelas, não como listas de tópicos.
- [ ] Quando uma regra é apresentada em uma tabela, os mesmos cenários NÃO devem ser repetidos em listas de tópicos — um tópico só deve ser incluído se apresentar uma regra, limite ou resultado distinto que a tabela não consiga contemplar.
- [ ] Cada regra que envolva um caso limite (edge case) relevante deve incluir, pelo menos, um contraexemplo (uma linha na tabela que defina um limite é considerada um contraexemplo).
- [ ] Exemplos duplicados ou quase idênticos foram consolidados — o conjunto deve ser **mínimo, porém completo**.
- [ ] Não restam perguntas sem resposta na especificação final.

O objetivo é obter o menor conjunto possível de regras e exemplos que defina o comportamento de forma precisa — sendo compacto o suficiente para ser lido em um minuto e completo o bastante para servir de base aos testes de aceitação.