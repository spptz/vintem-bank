import { useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import type { CadastroRequest } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoSenha } from '../components/CampoSenha'
import { CampoTexto } from '../components/CampoTexto'
import { useEnvio } from '../hooks/useEnvio'
import { gerarDadosFicticios } from '../util/dadosFicticios'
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
  // Guarda os dados gerados para mostrar a senha, que no campo aparece escondida.
  const [gerados, setGerados] = useState<CadastroRequest | null>(null)

  // Se a pessoa trocar o e-mail ou a senha, o lembrete estaria errado: ele some.
  const lembrete = gerados && dados.email === gerados.email && dados.senha === gerados.senha ? gerados : null

  function alterar(campo: keyof CadastroRequest, valor: string) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    // Some com o erro do campo assim que a pessoa começa a corrigi-lo.
    limparErro(campo)
  }

  function preencherComDadosFicticios() {
    const novos = gerarDadosFicticios()
    setDados(novos)
    setGerados(novos)
    for (const campo of Object.keys(novos)) limparErro(campo)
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

        <div className="rounded-xl border border-cobre/40 bg-cobre-claro p-4">
          <p className="text-sm">
            Este banco é fictício. <strong className="font-semibold">Não use seus dados reais</strong>, nem uma senha que
            você usa em outro lugar.
          </p>
          <button
            type="button"
            onClick={preencherComDadosFicticios}
            className="mt-2 text-sm font-semibold text-azul hover:underline"
          >
            {lembrete ? 'Gerar outros dados' : 'Preencher com dados fictícios'}
          </button>
          <div role="status">
            {lembrete && (
              <p className="mt-2 border-t border-cobre/30 pt-2 text-sm">
                Para entrar de novo depois, anote:
                <br />
                <span className="font-medium break-all">{lembrete.email}</span>
                <br />
                senha <span className="font-medium">{lembrete.senha}</span>
              </p>
            )}
          </div>
        </div>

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
