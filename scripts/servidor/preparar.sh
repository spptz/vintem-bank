#!/usr/bin/env bash
# Prepara um servidor Ubuntu novo para rodar o Vintém Bank. Pode ser rodado de novo sem estragar nada.
#
#   bash scripts/servidor/preparar.sh meu-site.brazilsouth.cloudapp.azure.com
set -euo pipefail
cd "$(dirname "$0")/../.."

DOMINIO="${1:?informe o endereço do site, sem https://}"
if [[ "$DOMINIO" == *[/:\ ]* ]]; then
	echo "Informe só o endereço, sem https:// nem barras. Ex.: meu-site.com" >&2
	exit 1
fi

echo "==> Memória extra em disco (swap de 2 GB)"
# Com 1 GB de memória, um pico derrubaria o banco. Com swap, o servidor só fica mais lento por um instante.
if ! grep -q "^/swapfile" /proc/swaps; then
	sudo fallocate -l 2G /swapfile
	sudo chmod 600 /swapfile
	sudo mkswap /swapfile >/dev/null
	sudo swapon /swapfile
	grep -q '^/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab >/dev/null
fi

echo "==> Docker, do repositório oficial, e atualizações automáticas de segurança"
sudo apt-get update -qq
sudo apt-get install -y -qq ca-certificates curl unattended-upgrades >/dev/null
if ! command -v docker >/dev/null; then
	sudo install -m 0755 -d /etc/apt/keyrings
	sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
	sudo chmod a+r /etc/apt/keyrings/docker.asc
	# shellcheck source=/dev/null
	. /etc/os-release
	echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $VERSION_CODENAME stable" |
		sudo tee /etc/apt/sources.list.d/docker.list >/dev/null
	sudo apt-get update -qq
	sudo apt-get install -y -qq docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin >/dev/null
fi

echo "==> Segredos"
if [[ -f .env.prod ]]; then
	echo "    .env.prod já existe e foi mantido."
else
	# umask 077: só o dono do arquivo consegue ler. As senhas são criadas aqui e nunca saem do servidor.
	(
		umask 077
		cat >.env.prod <<EOF
DOMINIO=$DOMINIO
DB_NAME=vintem_bank
DB_USER=vintem
DB_PASSWORD=$(openssl rand -hex 24)
DB_ROOT_PASSWORD=$(openssl rand -hex 24)
JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
JWT_EXPIRACAO=10m
EOF
	)
	echo "    .env.prod criado com senhas novas."
fi

echo "==> Backup do banco todo dia às 4h"
echo "0 4 * * * root bash $PWD/scripts/servidor/backup.sh >>/var/log/vintem-backup.log 2>&1" |
	sudo tee /etc/cron.d/vintem-backup >/dev/null

echo
echo "Servidor pronto. Para subir o site:  bash scripts/servidor/atualizar.sh"
