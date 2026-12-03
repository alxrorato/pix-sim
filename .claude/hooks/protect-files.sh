#!/bin/bash
# protect-files.sh
#
# Bloqueia modificações em arquivos protegidos. Cobre Edit/Write (via tool_input.file_path) e
# escritas feitas pelo Bash (via a string do comando). A barreira principal é o bloco
# `permissions.deny` do settings.json; este hook é defesa em profundidade, pois uma escrita via Bash
# suficientemente ofuscada ainda pode escapar de uma análise de texto.
#
# Requer `jq`. Sem ele o hook FALHA FECHADO (bloqueia tudo e explica), em vez de deixar passar sem avisar.
#
# Para liberar o Claude a criar Dockerfile, docker-compose e workflows (Fase 0), remova temporariamente
# esses padrões abaixo E as entradas correspondentes em `permissions.deny` no settings.json.

if ! command -v jq >/dev/null 2>&1; then
  echo "Bloqueado: 'jq' não encontrado. O hook de proteção depende dele. Instale o jq (ex.: 'winget install jqlang.jq' ou 'choco install jq' no Windows) e tente de novo." >&2
  exit 2
fi

INPUT=$(cat)
FILE_PATH=$(echo "$INPUT" | jq -r '.tool_input.file_path // empty')
COMMAND=$(echo "$INPUT" | jq -r '.tool_input.command // empty')

PROTECTED_PATTERNS=(
  # Configuração de produção e segredos
  "application-prod" "application-secrets" ".env"
  # Credenciais e keystores Java
  ".pem" ".key" ".p12" ".jks" ".keystore" ".truststore"
  # Integridade da ferramenta de build
  ".mvn/" "mvnw"
  # CI / deploy
  #".github/workflows" "Dockerfile" "docker-compose"
  # Guardrails do próprio Claude
  ".claude/"
  # Internos do git
  ".git/"
)

block() {
  echo "Bloqueado: $1 corresponde ao padrão protegido '$2'" >&2
  exit 2
}

# Retorna 0 (e preenche MATCH) se o texto referencia um caminho protegido.
# Modelos de ambiente (.env.example etc.) são liberados.
is_protected() {
  local t="$1"
  t="${t//.env.example/}"; t="${t//.env.sample/}"; t="${t//.env.template/}"
  local p
  for p in "${PROTECTED_PATTERNS[@]}"; do
    if [[ "$t" == *"$p"* ]]; then MATCH="$p"; return 0; fi
  done
  return 1
}

# Edit/Write: file_path é sempre alvo de escrita.
if [[ -n "$FILE_PATH" ]] && is_protected "$FILE_PATH"; then
  block "$FILE_PATH" "$MATCH"
fi

# Bash: só bloqueia se um ALVO DE ESCRITA for protegido. Comandos de leitura/execução
# (ex.: `./mvnw verify 2>&1 | tail`) passam.
if [[ -n "$COMMAND" ]]; then
  # Remove redirecionamentos inofensivos: 2>&1, >&2, >/dev/null
  CLEAN=$(echo "$COMMAND" | sed -E 's/[0-9]*>&[0-9-]+//g; s/[0-9]*>>?[[:space:]]*\/dev\/null//g')

  # 1) Alvos de redirecionamento (> arquivo, >> arquivo)
  REST="$CLEAN"
  while [[ "$REST" =~ \>\>?[[:space:]]*([^[:space:]\|\;\&\<\>]+) ]]; do
    TARGET="${BASH_REMATCH[1]}"
    is_protected "$TARGET" && block "redirecionamento para $TARGET" "$MATCH"
    REST="${REST#*"${BASH_REMATCH[0]}"}"
  done

  # 2) Comandos que modificam arquivos, analisados segmento a segmento (separados por && || ; |)
  while IFS= read -r SEG; do
    if [[ "$SEG" =~ ^[[:space:]]*(sudo[[:space:]]+)?(tee|mv|cp|rm|dd|install|truncate|chmod|chown)([[:space:]]|$) ]] \
       || [[ "$SEG" =~ (sed|perl)[[:space:]]+-[A-Za-z]*i ]]; then
      is_protected "$SEG" && block "comando que modifica arquivo protegido ($SEG)" "$MATCH"
    fi
  done < <(echo "$CLEAN" | sed -E 's/(&&|\|\||;|\|)/\n/g')
fi

exit 0
