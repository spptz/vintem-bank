#!/usr/bin/env bash
# Volta o banco para o estado de um backup. TUDO o que foi feito depois dele se perde.
#
#   sudo bash scripts/servidor/restaurar.sh backups/vintem-2026-12-19-040000.sql.gz
set -euo pipefail
cd "$(dirname "$0")/../.."

arquivo="${1:?informe o arquivo de backup}"
gzip -t "$arquivo" # confere se o arquivo está inteiro antes de mexer em qualquer coisa
COMPOSE=(docker compose -f docker-compose.prod.yml --env-file .env.prod)

read -rp "Trocar o banco atual pelo de $arquivo? Digite RESTAURAR para confirmar: " resposta
[[ "$resposta" == "RESTAURAR" ]] || { echo "Nada foi alterado."; exit 1; }

"${COMPOSE[@]}" stop api # ninguém movimenta dinheiro durante a troca
# Recria o banco vazio antes: uma tabela criada depois do backup não pode sobrar.
gunzip -c "$arquivo" | "${COMPOSE[@]}" exec -T mysql sh -c '
	export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
	mysql -uroot -e "DROP DATABASE \`$MYSQL_DATABASE\`; CREATE DATABASE \`$MYSQL_DATABASE\`;" &&
	exec mysql -uroot "$MYSQL_DATABASE"'
"${COMPOSE[@]}" up -d --no-build --wait api
echo "Banco restaurado."
