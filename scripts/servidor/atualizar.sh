#!/usr/bin/env bash
# Baixa a última versão publicada pelo GitHub Actions e sobe o site. Serve para a primeira vez e para as próximas.
#
# Para voltar a uma versão anterior, use o código do commit:  VERSAO=e387ad2... bash scripts/servidor/atualizar.sh
set -euo pipefail
cd "$(dirname "$0")/../.."

COMPOSE=(sudo --preserve-env=VERSAO docker compose -f docker-compose.prod.yml --env-file .env.prod)

git pull --ff-only
# Com o banco já no ar, guarda uma cópia antes: a versão nova pode trazer uma migration.
if [[ -n "$("${COMPOSE[@]}" ps -q mysql)" ]]; then
	sudo bash scripts/servidor/backup.sh
fi
"${COMPOSE[@]}" pull --quiet
"${COMPOSE[@]}" up -d --no-build --wait --wait-timeout 300
sudo docker image prune -f >/dev/null # apaga as imagens das versões antigas
"${COMPOSE[@]}" ps --format 'table {{.Service}}\t{{.Status}}'
