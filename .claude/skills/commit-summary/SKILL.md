---
name: commit-summary
model: claude-sonnet-5-5
description: Resume as alterações na branch atual e sugere uma mensagem de commit
context: fork
allowed-tools: Bash(git *), Bash(bash *), Read
---

## Contexto das alterações

!`bash .claude/skills/commit-summary/scripts/change-context.sh`

## Sua tarefa

Resuma as alterações nesta branch utilizando a estrutura presente em
`templates/summary.md` (relativo a esta skill) — mantenha a ordem das seções e o
cabeçalho 🔎, e preencha todos os campos (placeholders) com base no contexto das alterações obtido acima.

Mantenha o resumo conciso, prático e voltado para desenvolvedores. Baseie-se exclusivamente no diff e nos 
commits apresentados — não invente alterações que não existam. Caso uma seção não contenha informações 
(por exemplo, se nenhum teste foi alterado), indique isso de forma breve, em vez de preencher com conteúdo desnecessário.