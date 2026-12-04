# <Título da Funcionalidade>

**Como <papel>, quero <capacidade> para que <benefício>.**

<!--
Padrão para documentação/especificações. Mantenha esta estrutura para cada especificação:
- Título H1 (em formato de título), seguido pela história do usuário em negrito em uma única linha. 
- Uma seção "## Regras e Exemplos" contendo todas as regras. 
- Uma subseção "### Regra: Deve/Deveria…" para cada regra, separadas por uma linha divisória "---". 
- Exemplos apresentados como itens de lista ("O caso em que…"), OU uma tabela Markdown quando as entradas da regra variam de forma independente. 
- Pelo menos um "Contraexemplo" para cada regra que apresente um caso limite (edge case) relevante (uma linha de limite em uma tabela já conta como tal e não precisa ser repetida como item de lista). 
- NÃO inclua uma seção "Perguntas": todas as dúvidas devem ser esclarecidas antes de salvar o documento. 
Remova todos os comentários (incluindo este bloco) da especificação final.
-->

## Regras e Exemplos

### Regra: Deve <restrição única e testável, expressa como uma obrigação>

<Esclarecimento opcional de uma ou duas frases: escopo, definição de um termo-chave ou como esta regra se relaciona com (ou substitui) uma regra em outra especificação. 
Omitir se a regra for autoexplicativa.>

<!-- Formato de tabela — utilize quando as entradas variarem de forma independente. Inclua uma linha de limite (boundary row). -->

| <Entrada A> | <Entrada B> | <Saída> |
|---|---|---|
| <caso normal> | <caso normal> | <resultado> |
| <variante> | <variante> | <resultado> |
| <limite> | <limite> | <resultado> |

<Uma linha descrevendo a linha de limite e por que ela é relevante.>

---

### Regra: Deveria <restrição única e testável, expressa como uma obrigação>

<!-- Formato de lista — utilize quando houver um cenário principal acompanhado de exclusões. -->

- **Exemplo:** O caso em que <cenário normal concreto, com valores reais e o resultado esperado>.
- **Contraexemplo:** O caso em que <limite de negócio válido ou exclusão — não um erro (bug) — e o resultado resultante>.

---

<!-- Opcional. --> Adicione apenas quando as questões estiverem resolvidas e as decisões impactarem a implementação. -->
## Decisões definidas (para implementação)

- **<Decisão>:** <a resposta escolhida pelo usuário durante a fase de descoberta>
- **Fora do escopo:** <tudo o que foi explicitamente excluído desta história>