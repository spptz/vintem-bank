#!/usr/bin/env bash
# Confere, de fora, se o site publicado está de pé e protegido.
#
#   bash scripts/verificar-producao.sh https://seu-dominio             só consulta, pode rodar no site no ar
#   bash scripts/verificar-producao.sh https://vintem.localhost --completo   também cria uma conta de teste
set -uo pipefail

SITE="${1:?informe o endereço, ex.: https://vintem.localhost}"
SITE="${SITE%/}"
HOST="${SITE#https://}"
falhas=0

# Em *.localhost o certificado é feito pelo próprio Caddy, e o curl não o conhece. Num domínio real, ele é conferido.
OPCOES=(-sS --max-time 20)
# --connect-to muda só a porta em que o curl conecta: para o site, o endereço continua sendo o normal.
[[ "$HOST" == *localhost ]] && OPCOES+=(-k
	--connect-to "$HOST:443:127.0.0.1:${PORTA_HTTPS:-443}"
	--connect-to "$HOST:80:127.0.0.1:${PORTA_HTTP:-80}")

conferir() { # descrição, esperado (regex), recebido
	if grep -qiE -- "$2" <<<"$3"; then
		echo "  ok     $1"
	else
		echo "  FALHOU $1"
		echo "         esperado: $2"
		echo "         recebido: $(head -c 300 <<<"$3")"
		falhas=$((falhas + 1))
	fi
}
status() { curl "${OPCOES[@]}" -o /dev/null -w '%{http_code}' "$@"; }

echo "HTTPS"
conferir "http:// vai para https://" "^30[18] https://$HOST/" \
	"$(curl "${OPCOES[@]}" -o /dev/null -w '%{http_code} %{redirect_url}' "http://$HOST/")"

echo "Site"
cabecalhos=$(curl "${OPCOES[@]}" -D - -o /dev/null "$SITE/")
conferir "página inicial" "^HTTP/[0-9.]+ 200" "$cabecalhos"
conferir "CSP sem scripts de fora nem no meio da página" "^content-security-policy: default-src 'none'; script-src 'self';" "$cabecalhos"
conferir "não abre dentro de outro site" "^x-frame-options: DENY" "$cabecalhos"
conferir "nosniff" "^x-content-type-options: nosniff" "$cabecalhos"
conferir "a página é sempre conferida" "^cache-control: no-cache" "$cabecalhos"
[[ "$HOST" != *localhost ]] && conferir "HSTS de 1 ano" "^strict-transport-security: max-age=31536000" "$cabecalhos"
conferir "não revela qual é o servidor" "^0$" "$(grep -ciE '^(server|via|x-powered-by):' <<<"$cabecalhos")"
conferir "rota do React (/extrato) abre direto" "^200$" "$(status "$SITE/extrato")"
asset=$(curl "${OPCOES[@]}" "$SITE/" | grep -oE '/assets/[^"]+\.js' | head -1)
conferir "arquivos em /assets ficam em cache" "^cache-control: .*immutable" "$(curl "${OPCOES[@]}" -D - -o /dev/null "$SITE$asset")"
previa=$(curl "${OPCOES[@]}" "$SITE/" | grep -oE 'og:image" content="https://[^"]+' | sed -E 's#.*https://[^/]+##')
conferir "cartão do link (WhatsApp, LinkedIn) tem imagem" "^200 image/png" "$(curl "${OPCOES[@]}" -o /dev/null -w '%{http_code} %{content_type}' "$SITE$previa")"
conferir "arquivo que não existe dá 404" "^404$" "$(status "$SITE/assets/nao-existe.js")"

echo "API"
conferir "sem login dá 401" "^401$" "$(status "$SITE/api/conta")"
conferir "e-mail sem cadastro dá 401, como senha errada" "^401$" "$(status "$SITE/api/auth/login" \
	-H 'Content-Type: application/json' -d '{"identificador":"ninguem@exemplo.com","senha":"errada"}')"
api=$(curl "${OPCOES[@]}" -D - -o /dev/null "$SITE/api/conta")
conferir "cabeçalhos sem repetição" "^1$" "$(grep -ci '^x-content-type-options:' <<<"$api")"
conferir "saúde da API não aparece para fora" "^404$" "$(status "$SITE/api/actuator/health")"

if [[ "${2:-}" == "--completo" ]]; then
	echo "Fluxo com uma conta de teste"
	pasta=$(mktemp -d)
	trap 'rm -rf "$pasta"' EXIT
	resposta=$(curl "${OPCOES[@]}" -D "$pasta/cab" -H 'Content-Type: application/json' "$SITE/api/auth/cadastro" \
		-d '{"nome":"Teste Automatico","cpf":"529.982.247-25","email":"verificacao@exemplo.com","senha":"senhaForte123"}')
	conferir "cadastro" "^HTTP/[0-9.]+ 201" "$(cat "$pasta/cab")"
	conferir "cookie de sessão protegido" "^set-cookie: vintem_refresh=.*Path=/api/auth.*Secure.*HttpOnly.*SameSite=Strict" "$(cat "$pasta/cab")"
	token=$(sed -E 's/.*"token":"([^"]+)".*/\1/' <<<"$resposta")
	deposito=(-X POST "$SITE/api/depositos" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d '{"valor":150.00}')
	conferir "depósito" "^201$" "$(status "${deposito[@]}" -H 'Idempotency-Key: verificacao-0001')"
	conferir "o saldo mudou" '"saldo":150.00' "$(curl "${OPCOES[@]}" -H "Authorization: Bearer $token" "$SITE/api/conta")"
	# Um PNG de 1×1: confere se o Java do container consegue processar imagens.
	base64 -d >"$pasta/foto.png" <<<'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=='
	conferir "foto de perfil" "^200$" "$(cd "$pasta" && status -X PUT "$SITE/api/perfil/foto" -H "Authorization: Bearer $token" -F "foto=@foto.png;type=image/png")"

	# Pix para a conta de demonstração, que a API cria ao subir.
	json=(-H "Authorization: Bearer $token" -H 'Content-Type: application/json')
	conferir "busca da chave Pix mostra quem vai receber" '"nome":"Conta de Demonstração".*"conta":"123456-0"' \
		"$(curl "${OPCOES[@]}" "${json[@]}" "$SITE/api/pix/consultas" -d '{"tipo":"EMAIL","chave":"demonstracao@vintem.invalid"}')"
	pix='{"tipo":"EMAIL","chave":"demonstracao@vintem.invalid","contaConfirmada":"123456-0","valor":20.00}'
	conferir "Pix" '"viaPix":true' \
		"$(curl "${OPCOES[@]}" "${json[@]}" -H 'Idempotency-Key: verificacao-0002' "$SITE/api/pix/transferencias" -d "$pix")"
	conferir "o Pix conta no limite" '"usado":20.00' "$(curl "${OPCOES[@]}" "${json[@]}" "$SITE/api/limites")"

	# A pessoa tenta fingir um endereço diferente a cada vez. O Caddy precisa ignorar isso.
	for i in $(seq 1 31); do
		ultimo=$(status -H "X-Forwarded-For: 10.0.0.$i" -H 'Content-Type: application/json' "$SITE/api/auth/login" \
			-d '{"identificador":"ninguem@exemplo.com","senha":"errada"}')
	done
	conferir "mudar o X-Forwarded-For não escapa do limite de tentativas" "^429$" "$ultimo"
fi

echo
if ((falhas > 0)); then
	echo "$falhas verificação(ões) falharam."
	exit 1
fi
echo "Tudo certo."
