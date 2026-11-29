#!/bin/bash
if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "Aviso: esta pasta ainda não é um repositório git (rode 'git init')."
  exit 0
fi
BRANCH=$(git branch --show-current)
echo "Branch: $BRANCH"
echo ""
echo "Alterações não commitadas:"
git --no-pager diff --stat
STAGED=$(git --no-pager diff --cached --stat)
if [ -n "$STAGED" ]; then
  echo ""
  echo "Staged:"
  echo "$STAGED"
fi
echo ""
echo "Workflow: /discover > /accept > /tdd (repetir) > /review > /commit-summary"
