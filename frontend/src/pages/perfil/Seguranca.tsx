import { useState, type SubmitEvent } from 'react'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { Botao } from '../../components/Botao'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { CampoSenha } from '../../components/CampoSenha'
import { useEnvio } from '../../hooks/useEnvio'
import { erroNaSenhaNova } from '../../util/validacao'

export function Seguranca() {
  return (
    <div className="mx-auto max-w-2xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Segurança" voltarPara="/perfil" />
      <div className="mt-6 space-y-5">
        <AlterarSenha />
        <OutrosDispositivos />
      </div>
    </div>
  )
}

const VAZIO = { senhaAtual: '', novaSenha: '', repeticao: '' }

function AlterarSenha() {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [dados, setDados] = useState(VAZIO)
  const [alterada, setAlterada] = useState(false)

  function alterar(campo: keyof typeof VAZIO, valor: string) {
    setDados((atual) => ({ ...atual, [campo]: valor }))
    limparErro(campo)
    setAlterada(false)
  }

  function validar() {
    const { senhaAtual, novaSenha, repeticao } = dados
    return {
      senhaAtual: senhaAtual ? undefined : 'Informe a senha atual.',
      novaSenha:
        erroNaSenhaNova(novaSenha) ??
        (novaSenha === senhaAtual ? 'A nova senha precisa ser diferente da atual.' : undefined),
      // A repetição só existe aqui no front: serve para pegar um erro de digitação, e a API não precisa dela.
      repeticao: repeticao === novaSenha ? undefined : 'As senhas não são iguais.',
    }
  }

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar(validar(), async () => {
      await requisitarAutenticado<void>('/auth/senha', {
        method: 'POST',
        corpo: { senhaAtual: dados.senhaAtual, novaSenha: dados.novaSenha },
      })
      setDados(VAZIO)
      setAlterada(true)
    })
  }

  return (
    <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
      <h2 className="text-lg font-semibold">Alterar senha</h2>
      <p className="mt-1 text-sm text-tinta-suave">
        Ao trocar a senha, você sai dos outros dispositivos e continua conectado neste.
      </p>

      <form onSubmit={aoEnviar} noValidate className="mt-5 flex flex-col gap-5">
        {erro && <Alerta>{erro}</Alerta>}
        <CampoSenha
          rotulo="Senha atual"
          name="senhaAtual"
          autoComplete="current-password"
          value={dados.senhaAtual}
          onChange={(e) => alterar('senhaAtual', e.target.value)}
          erro={erros.senhaAtual}
        />
        <CampoSenha
          rotulo="Nova senha"
          name="novaSenha"
          autoComplete="new-password"
          maxLength={72}
          value={dados.novaSenha}
          onChange={(e) => alterar('novaSenha', e.target.value)}
          erro={erros.novaSenha}
          dica="Mínimo de 8 caracteres, com letras e números."
        />
        <CampoSenha
          rotulo="Repita a nova senha"
          name="repeticao"
          autoComplete="new-password"
          maxLength={72}
          value={dados.repeticao}
          onChange={(e) => alterar('repeticao', e.target.value)}
          erro={erros.repeticao}
        />
        <div className="flex flex-wrap items-center gap-x-4 gap-y-3">
          <Botao type="submit" carregando={enviando}>
            {enviando ? 'Alterando…' : 'Alterar senha'}
          </Botao>
          <p role="status" className="text-sm font-medium text-verde">
            {alterada && 'Senha alterada.'}
          </p>
        </div>
      </form>
    </section>
  )
}

function OutrosDispositivos() {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, enviar } = useEnvio()
  const [feito, setFeito] = useState(false)

  function aoSair() {
    setFeito(false)
    void enviar({}, async () => {
      await requisitarAutenticado<void>('/auth/sessoes/encerrar-outras', { method: 'POST' })
      setFeito(true)
    })
  }

  return (
    <section className="rounded-xl border border-borda bg-white p-5 sm:p-6">
      <h2 className="text-lg font-semibold">Outros dispositivos</h2>
      <p className="mt-1 text-sm text-tinta-suave">
        Esqueceu a conta aberta em outro celular ou computador? Saia de todos, menos deste. Pode levar cerca de 10
        minutos para valer em todos eles.
      </p>
      <div className="mt-5 flex flex-col gap-4">
        {erro && <Alerta>{erro}</Alerta>}
        <div className="flex flex-wrap items-center gap-x-4 gap-y-3">
          <Botao variante="secundario" onClick={aoSair} carregando={enviando}>
            Sair dos outros dispositivos
          </Botao>
          <p role="status" className="text-sm font-medium text-verde">
            {feito && 'Pronto. Só este dispositivo continua conectado.'}
          </p>
        </div>
      </div>
    </section>
  )
}
