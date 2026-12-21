#!/usr/bin/env bash
# Dá ou tira o papel de administrador. É o único jeito: o site não tem rota nem botão para isso.
#
#   bash scripts/servidor/admin.sh promover voce@exemplo.com
#   bash scripts/servidor/admin.sh rebaixar voce@exemplo.com
#
# Vale na hora: a API confere o papel no banco a cada pedido. No site, saia e entre de novo para o menu mudar.
set -euo pipefail
cd "$(dirname "$0")/../.."

acao=${1:-}
email=${2:-}
case "$acao" in
	promover) papel=ADMIN ;;
	rebaixar) papel=CLIENTE ;;
	*) echo "Uso: bash scripts/servidor/admin.sh promover|rebaixar e-mail"; exit 1 ;;
esac
# O e-mail entra no SQL: só passa um formato simples, sem aspas, barras ou espaços.
if [[ ! "$email" =~ ^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$ ]]; then
	echo "E-mail inválido: $email"
	exit 1
fi
email=${email,,} # o banco guarda os e-mails em minúsculas

# No servidor, o Docker pede sudo; onde ele não funciona (ou não precisa), roda direto.
SUDO=$([[ $(id -u) -ne 0 ]] && sudo -n true 2>/dev/null && echo sudo || true)
$SUDO docker compose -f docker-compose.prod.yml --env-file .env.prod exec -T mysql \
	sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -N "$MYSQL_DATABASE"' <<SQL
UPDATE usuario SET papel = '$papel' WHERE email = '$email';
SELECT IF(ROW_COUNT() = 1, 'Feito: $email agora é $papel.', 'Nenhuma conta mudou: confira o e-mail, ou ela já era $papel.');
SQL
