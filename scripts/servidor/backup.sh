#!/usr/bin/env bash
# Guarda uma cópia do banco em backups/ e apaga as que têm mais de 7 dias.
#
# Estas cópias protegem contra um erro nosso (uma migration ruim, um DELETE sem WHERE), mas ficam no
# mesmo disco: se a máquina for apagada, vão junto. Para guardar fora, copie a pasta para outro lugar.
set -euo pipefail
cd "$(dirname "$0")/../.."
umask 077 # o arquivo tem os dados de todo mundo: só o dono lê
mkdir -p backups

destino="backups/vintem-$(date +%Y-%m-%d-%H%M%S).sql.gz"
# --single-transaction: a cópia é uma foto de um instante só, sem travar as operações em andamento.
# A senha já está dentro do container, então não passa pela linha de comando.
docker compose -f docker-compose.prod.yml --env-file .env.prod exec -T mysql sh -c \
	'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --single-transaction --no-tablespaces "$MYSQL_DATABASE"' |
	gzip >"$destino.parcial"
# Só ganha o nome final se deu tudo certo: um backup pela metade nunca parece um backup bom.
mv "$destino.parcial" "$destino"
find backups \( -name 'vintem-*.sql.gz' -o -name '*.parcial' \) -mtime +7 -delete
echo "Backup: $destino ($(du -h "$destino" | cut -f1))"
