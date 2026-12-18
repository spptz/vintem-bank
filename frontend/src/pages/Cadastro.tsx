import { useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import { ErroDaApi } from '../api/cliente'
import type { CadastroRequest } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoTexto } from '../components/CampoTexto'
import { cpfValido, formatarCpf } from '../util/cpf'

type Erros = Partial<Record<keyof CadastroRequest, string>>

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** As mesmas regras do CadastroRequest no back-end, para avisar antes de enviar. */
function validar(dados: CadastroRequest): Erros {
  const erros: Erros = {}
  if (!dados.nome.trim()) erros.nome = 'Informe o nome.'
  else if (dados.nome.trim().length > 120) erros.nome = 'O nome pode ter no máximo 120 caracteres.'

  if (!dados.cpf) erros.cpf = 'Informe o CPF.'
  else if (!cpfValido(dados.cpf)) erros.cpf = 'CPF inválido.'

  if (!dados.email.trim()) erros.email = 'Informe o e-mail.'
  else if (!EMAIL.test(dados.email.trim())) erros.email = 'E-mail inválido.'

  if (!dados.senha) erros.senha = 'Informe a senha.'
  else if (dados.senha.length < 8 || dados.senha.length > 72) erros.senha = 'A senha deve ter entre 8 e 72 caracteres.'
  else if (!/\p{L}/u.test(dados.senha) || !/\d/.test(dados.senha))
    erros.senha = 'A senha deve ter pelo menos uma letra e um número.'
  return erros
}

export function Cadastro() {
  const { cadastrar } = useAuth()

  // Um único estado com o formulário inteiro, tipado pelo próprio CadastroRequest.
  const [dados, setDados] = useState<CadastroRequest>({ nome: '', cpf: '', email: '', senha: '' })
  const [erros, setErros] = useState<Erros>({})
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  function alterar(campo: keyof CadastroRequest, valor: string) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    // Some com o erro do campo assim que a pessoa começa a corrigi-lo.
    setErros((atual) => ({ ...atual, [campo]: undefined }))
  }

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    const encontrados = validar(dados)
    setErros(encontrados)
    setErro(null)
    if (Object.keys(encontrados).length > 0) return

    setEnviando(true)
    try {
      await cadastrar({ ...dados, nome: dados.nome.trim(), email: dados.email.trim() })
    } catch (e) {
      if (e instanceof ErroDaApi) {
        setErro(e.message)
        setErros(e.campos)
      } else {
        setErro('Algo deu errado. Tente de novo.')
      }
      setEnviando(false)
    }
  }

  return (
    <>
      <h1 className="text-3xl font-semibold">Abrir conta</h1>
      <p className="mt-2 text-tinta-suave">Leva um minuto. A conta é criada na hora, com saldo zero.</p>

      <form onSubmit={aoEnviar} noValidate className="mt-8 flex flex-col gap-5">
        {erro && <Alerta>{erro}</Alerta>}

        <CampoTexto
          rotulo="Nome completo"
          name="nome"
          autoComplete="name"
          autoFocus
          maxLength={120}
          value={dados.nome}
          onChange={(e) => alterar('nome', e.target.value)}
          erro={erros.nome}
        />
        <CampoTexto
          rotulo="CPF"
          name="cpf"
          inputMode="numeric"
          placeholder="000.000.000-00"
          value={dados.cpf}
          onChange={(e) => alterar('cpf', formatarCpf(e.target.value))}
          erro={erros.cpf}
        />
        <CampoTexto
          rotulo="E-mail"
          name="email"
          type="email"
          autoComplete="email"
          value={dados.email}
          onChange={(e) => alterar('email', e.target.value)}
          erro={erros.email}
        />
        <CampoTexto
          rotulo="Senha"
          name="senha"
          type="password"
          autoComplete="new-password"
          maxLength={72}
          value={dados.senha}
          onChange={(e) => alterar('senha', e.target.value)}
          erro={erros.senha}
          dica="Mínimo de 8 caracteres, com letras e números."
        />

        <Botao type="submit" carregando={enviando} className="mt-1 w-full">
          {enviando ? 'Criando conta…' : 'Criar conta'}
        </Botao>
      </form>

      <p className="mt-8 text-center text-sm text-tinta-suave">
        Já tem conta?{' '}
        <Link to="/entrar" className="font-semibold text-azul hover:underline">
          Entrar
        </Link>
      </p>
    </>
  )
}
