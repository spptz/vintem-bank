import { useId, useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import { ErroDaApi } from '../api/cliente'
import { useAuth } from '../auth/useAuth'
import { Alerta } from '../components/Alerta'
import { Botao } from '../components/Botao'
import { CampoTexto } from '../components/CampoTexto'

export function Entrar() {
  const { entrar, estado } = useAuth()

  // Cada useState é um pedaço de memória do componente: quando muda,
  // o React chama a função de novo e redesenha a tela.
  const [identificador, setIdentificador] = useState('')
  const [senha, setSenha] = useState('')
  const [senhaVisivel, setSenhaVisivel] = useState(false)
  const idSenha = useId()
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [errosDosCampos, setErrosDosCampos] = useState<Record<string, string>>({})

  const aviso = estado.fase === 'anonimo' ? estado.aviso : undefined

  async function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault() // impede o navegador de recarregar a página

    const faltando: Record<string, string> = {}
    if (!identificador.trim()) faltando.identificador = 'Informe o e-mail ou o CPF.'
    if (!senha) faltando.senha = 'Informe a senha.'
    setErrosDosCampos(faltando)
    setErro(null)
    if (Object.keys(faltando).length > 0) return

    setEnviando(true)
    try {
      await entrar({ identificador: identificador.trim(), senha })
      // Deu certo: o estado vira "autenticado" e <SomenteVisitante> redireciona.
    } catch (e) {
      if (e instanceof ErroDaApi) {
        setErro(e.message)
        setErrosDosCampos(e.campos)
      } else {
        setErro('Algo deu errado. Tente de novo.')
      }
      setEnviando(false)
    }
  }

  return (
    <>
      <h1 className="text-3xl font-semibold">Entrar</h1>
      <p className="mt-2 text-tinta-suave">Use seu e-mail ou CPF e a sua senha.</p>

      <form onSubmit={aoEnviar} noValidate className="mt-8 flex flex-col gap-5">
        {aviso && !erro && <Alerta tipo="info">{aviso}</Alerta>}
        {erro && <Alerta>{erro}</Alerta>}

        <CampoTexto
          rotulo="E-mail ou CPF"
          name="identificador"
          autoComplete="username"
          autoFocus
          value={identificador}
          onChange={(e) => setIdentificador(e.target.value)}
          erro={errosDosCampos.identificador}
        />
        <CampoTexto
          rotulo="Senha"
          id={idSenha}
          name="senha"
          type={senhaVisivel ? 'text' : 'password'}
          autoComplete="current-password"
          value={senha}
          onChange={(e) => setSenha(e.target.value)}
          erro={errosDosCampos.senha}
          acessorio={
            // type="button": sem ele, o clique enviaria o formulário.
            <button
              type="button"
              onClick={() => setSenhaVisivel((v) => !v)}
              aria-controls={idSenha}
              className="h-9 rounded-md px-3 text-sm font-semibold text-azul hover:bg-azul-claro"
            >
              {senhaVisivel ? 'Ocultar' : 'Mostrar'}
              <span className="sr-only"> senha</span>
            </button>
          }
        />

        <Botao type="submit" carregando={enviando} className="mt-1 w-full">
          {enviando ? 'Entrando…' : 'Entrar'}
        </Botao>
      </form>

      <p className="mt-8 text-center text-sm text-tinta-suave">
        Ainda não tem conta?{' '}
        <Link to="/cadastro" className="font-semibold text-azul hover:underline">
          Abrir conta
        </Link>
      </p>
    </>
  )
}
