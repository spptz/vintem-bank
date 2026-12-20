// Gera o par de chaves VAPID dos avisos no celular (Web Push).
// Uso:  node scripts/gerar-chaves-push.mjs
// Cole as duas linhas no .env (desenvolvimento) ou no .env.prod (servidor). A privada é segredo: nunca no Git.
// Trocar as chaves desliga os avisos de todos os aparelhos já inscritos; cada um precisa ativar de novo.
import { generateKeyPairSync } from 'node:crypto'

const { publicKey, privateKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' })
const publica = publicKey.export({ format: 'jwk' })
const privada = privateKey.export({ format: 'jwk' })
const bytes = (texto) => Buffer.from(texto, 'base64url')

// A Web Push usa a chave pública "descomprimida": 0x04, depois x e y.
const pontoPublico = Buffer.concat([Buffer.from([4]), bytes(publica.x), bytes(publica.y)]).toString('base64url')
console.log(`VAPID_CHAVE_PUBLICA=${pontoPublico}`)
console.log(`VAPID_CHAVE_PRIVADA=${privada.d}`)
