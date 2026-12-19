import { useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import type { CadastroRequest } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoSenha } from '../components/CampoSenha'
import { CampoTexto } from '../components/CampoTexto'
import { useEnvio } from '../hooks/useEnvio'
import { cpfValido, formatarCpf } from '../util/cpf'
import { erroNaSenhaNova, erroNoEmail, erroNoNome } from '../util/validacao'

type Erros = Partial<Record<keyof CadastroRequest, string>>

/** As mesmas regras do CadastroRequest no back-end, para avisar antes de enviar. */
function validar(dados: CadastroRequest): Erros {
  return {
    nome: erroNoNome(dados.nome),
    cpf: !dados.cpf ? 'Informe o CPF.' : cpfValido(dados.cpf) ? undefined : 'CPF inválido.',
    email: erroNoEmail(dados.email),
    senha: erroNaSenhaNova(dados.senha),
  }
}

export function Cadastro() {
  const { cadastrar } = useAuth()

  // Um único estado com o formulário inteiro, tipado pelo próprio CadastroRequest.
  const [dados, setDados] = useState<CadastroRequest>({ nome: '', cpf: '', email: '', senha: '' })
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()

  function alterar(campo: keyof CadastroRequest, valor: string) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    // Some com o erro do campo assim que a pessoa começa a corrigi-lo.
    limparErro(campo)
  }

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    // Deu certo: a sessão vira "autenticado" e <SomenteVisitante> redireciona.
    void enviar(validar(dados), () =>
      cadastrar({ ...dados, nome: dados.nome.trim(), email: dados.email.trim() }),
    )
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
        <CampoSenha
          rotulo="Senha"
          name="senha"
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
