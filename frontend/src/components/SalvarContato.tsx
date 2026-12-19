import { useState, type SubmitEvent } from 'react'
import type { Contato, Titular } from '../api/tipos'
import { useAuth } from '../auth/useAuth'
import { useEnvio } from '../hooks/useEnvio'
import { Alerta } from './Alerta'
import { Botao } from './Botao'
import { CampoTexto } from './CampoTexto'

interface SalvarContatoProps {
  titular: Titular
  jaSalvo: boolean
  aoSalvar: () => void
}

/** Oferece guardar quem recebeu. O apelido é opcional. */
export function SalvarContato({ titular, jaSalvo, aoSalvar }: SalvarContatoProps) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [aberto, setAberto] = useState(false)
  const [apelido, setApelido] = useState('')

  if (jaSalvo) {
    return (
      <p role="status" className="text-center text-sm text-tinta-suave">
        {titular.nome} está nos seus contatos.
      </p>
    )
  }
  if (!aberto) {
    return (
      <Botao type="button" variante="fantasma" className="w-full" onClick={() => setAberto(true)}>
        Salvar nos contatos
      </Botao>
    )
  }

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar({}, async () => {
      // Salvamos a conta, mesmo quando ela foi achada por uma chave Pix: a chave pode mudar de dono, a conta não.
      await requisitarAutenticado<Contato>('/contatos', { method: 'POST', corpo: { conta: titular.conta, apelido } })
      aoSalvar()
    })
  }

  return (
    <form onSubmit={aoEnviar} noValidate className="flex flex-col gap-4 rounded-xl border border-borda bg-white p-5">
      {erro && <Alerta>{erro}</Alerta>}
      <CampoTexto
        rotulo="Apelido (opcional)"
        name="apelido"
        autoComplete="off"
        autoFocus
        maxLength={40}
        placeholder={titular.nome}
        value={apelido}
        onChange={(e) => {
          setApelido(e.target.value)
          limparErro('apelido')
        }}
        erro={erros.apelido}
        dica="Só você vê. A pessoa não é avisada."
      />
      <div className="flex gap-3">
        <Botao type="submit" carregando={enviando}>
          {enviando ? 'Salvando…' : 'Salvar contato'}
        </Botao>
        <Botao type="button" variante="secundario" disabled={enviando} onClick={() => setAberto(false)}>
          Cancelar
        </Botao>
      </div>
    </form>
  )
}
