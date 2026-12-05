#!/usr/bin/env bash
#
# Print the change context for the current branch: base + current branch names,
# changed files, commits ahead of base, and the full diff. Used by the
# commit-summary skill via a !`…` injection, so its stdout lands in the model's
# context before the summary is written.
#
# Resolves the base branch instead of hardcoding "main", so it works on master
# repos and degrades gracefully when run while ON the base branch.
#
# Exibe o contexto de alterações para a branch atual: nomes da branch base e da branch atual,
# arquivos alterados, commits à frente da base e o diff completo. Utilizado pela
# funcionalidade `commit-summary` por meio de uma injeção `!…`, de modo que a saída (stdout)
# seja incluída no contexto do modelo antes da geração do resumo.
#
# Determina a branch base dinamicamente, em vez de usar "main" como valor fixo;
# assim, funciona também em repositórios que utilizam "master" como base e
# comporta-se adequadamente caso o comando seja executado estando, ele próprio,
# na branch base.
set -euo pipefail

# Base branch: prefira o padrão do repositório remoto (origin/HEAD), depois main, e em seguida master.
base="$(git symbolic-ref --quiet --short refs/remotes/origin/HEAD 2>/dev/null | sed 's@^origin/@@' || true)"
if [ -z "${base:-}" ]; then
  if git rev-parse --verify --quiet main >/dev/null; then
    base="main"
  elif git rev-parse --verify --quiet master >/dev/null; then
    base="master"
  fi
fi

branch="$(git branch --show-current)"

echo "Base branch:    ${base:-<none found>}"
echo "Current branch: ${branch:-<detached HEAD>}"
echo

# Se não foi possível determinar uma base, ou se estamos posicionados sobre ela, não há um intervalo para calcular a diferença (diff).
if [ -z "${base:-}" ]; then
  echo "No base branch found — cannot compute a diff range."
  exit 0
fi
if [ "$branch" = "$base" ]; then
  echo "Currently on the base branch ($base) — no branch changes to summarize."
  echo "Showing uncommitted working-tree changes instead:"
  echo
  echo "Changed files:"
  git diff --name-only
  echo
  echo "Code diff:"
  git diff
  exit 0
fi

echo "Changed files:"
git diff --name-only "$base...HEAD"
echo
echo "Recent commits:"
git log --oneline "$base..HEAD"
echo
echo "Code diff:"
git diff "$base...HEAD"
