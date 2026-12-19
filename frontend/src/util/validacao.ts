// Regras de formulário usadas em mais de uma tela. São as mesmas do back-end,
// repetidas aqui só para avisar antes de enviar: quem decide de verdade é a API.
// Cada função devolve a mensagem de erro, ou undefined se estiver tudo certo.

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function erroNoNome(nome: string): string | undefined {
  if (!nome.trim()) return 'Informe o nome.'
  if (nome.trim().length > 120) return 'O nome pode ter no máximo 120 caracteres.'
}

export function erroNoEmail(email: string): string | undefined {
  if (!email.trim()) return 'Informe o e-mail.'
  if (!EMAIL.test(email.trim())) return 'E-mail inválido.'
}

export function erroNaSenhaNova(senha: string): string | undefined {
  if (!senha) return 'Informe a senha.'
  if (senha.length < 8 || senha.length > 72) return 'A senha deve ter entre 8 e 72 caracteres.'
  if (!/\p{L}/u.test(senha) || !/\d/.test(senha)) return 'A senha deve ter pelo menos uma letra e um número.'
  // O limite do BCrypt é em bytes, e letras com acento ocupam mais de um.
  if (new TextEncoder().encode(senha).length > 72)
    return 'Senha longa demais. Letras com acento e emojis ocupam mais espaço: use menos caracteres.'
}
