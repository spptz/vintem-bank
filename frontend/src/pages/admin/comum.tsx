import { useState, type SubmitEvent } from 'react'
import { Link } from 'react-router'
import type { AcaoAdmin, StatusConta, TipoAcaoAdmin } from '../../api/tipos'
import { Alerta } from '../../components/Alerta'
import { Botao } from '../../components/Botao'
import { CampoTexto } from '../../components/CampoTexto'
import { useEnvio } from '../../hooks/useEnvio'
import { formatarDataHora } from '../../util/formato'

const MAXIMO_DO_MOTIVO = 200

/**
 * O que foi feito, em duas formas: sozinha, no histórico de uma conta ("bloqueou"), e com quem, no registro
 * geral ("bloqueou a conta de", seguido do nome).
 */
const ACAO: Record<TipoAcaoAdmin, { sozinha: string; comQuem: string }> = {
  VER_EXTRATO: { sozinha: 'viu o extrato', comQuem: 'viu o extrato de' },
  VER_COMPROVANTE: { sozinha: 'viu um comprovante', comQuem: 'viu um comprovante de' },
  BLOQUEAR: { sozinha: 'bloqueou', comQuem: 'bloqueou a conta de' },
  DESBLOQUEAR: { sozinha: 'desbloqueou', comQuem: 'desbloqueou a conta de' },
  ESTORNAR: { sozinha: 'estornou', comQuem: 'estornou uma transferência recebida por' },
}

/** "Ativa" em verde, "Bloqueada" em vermelho: o estado da conta, de relance. */
export function Situacao({ status }: { status: StatusConta }) {
  const estilo = {
    ATIVA: 'bg-verde/10 text-verde',
    BLOQUEADA: 'bg-erro-claro text-erro',
    ENCERRADA: 'bg-fundo text-tinta-suave',
  }[status]
  const nome = { ATIVA: 'Ativa', BLOQUEADA: 'Bloqueada', ENCERRADA: 'Encerrada' }[status]
  return <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${estilo}`}>{nome}</span>
}

/** Uma linha do registro. `semConta` esconde a conta quando a lista já é de uma conta só. */
export function LinhaDeAcao({ acao, semConta = false }: { acao: AcaoAdmin; semConta?: boolean }) {
  return (
    <li className="py-3 text-sm">
      <p>
        <span className="font-semibold">{acao.admin}</span> {semConta ? ACAO[acao.tipo].sozinha : ACAO[acao.tipo].comQuem}
        {!semConta && (
          <>
            {' '}
            <Link to={`/admin/contas/${acao.conta}`} className="font-medium text-azul hover:underline">
              {acao.titular}
            </Link>
          </>
        )}
        {acao.transacaoId !== null && (
          <>
            {' · '}
            <Link to={`/admin/transacoes/${acao.transacaoId}`} className="text-azul hover:underline">
              transação {acao.transacaoId}
            </Link>
          </>
        )}
      </p>
      {acao.motivo && <p className="mt-0.5 text-tinta-suave">“{acao.motivo}”</p>}
      <p className="mt-0.5 text-xs text-tinta-suave">{formatarDataHora(acao.dataHora)}</p>
    </li>
  )
}

interface AcaoComMotivoProps {
  /** O botão que abre o formulário, ex.: "Bloquear conta". */
  rotulo: string
  /** O que vai acontecer, dito antes de confirmar. */
  explicacao: string
  /** O botão final, ex.: "Confirmar bloqueio". */
  confirmar: string
  /** Bloquear e estornar são sérios: botão vermelho. Desbloquear, não. */
  perigo?: boolean
  aoConfirmar: (motivo: string) => Promise<void>
}

/**
 * Bloquear, desbloquear e estornar sempre pedem um motivo, que fica no registro para sempre. Em dois passos:
 * primeiro o botão abre o formulário, depois a confirmação faz. Um clique sem querer não muda nada.
 */
export function AcaoComMotivo({ rotulo, explicacao, confirmar, perigo = false, aoConfirmar }: AcaoComMotivoProps) {
  const [aberto, setAberto] = useState(false)
  const [motivo, setMotivo] = useState('')
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar({ motivo: motivo.trim() ? undefined : 'Diga o motivo. Ele fica no registro.' }, async () => {
      await aoConfirmar(motivo.trim())
      setAberto(false)
      setMotivo('')
    })
  }

  if (!aberto) {
    return (
      <Botao variante={perigo ? 'perigo' : 'secundario'} onClick={() => setAberto(true)}>
        {rotulo}
      </Botao>
    )
  }
  return (
    <form onSubmit={aoEnviar} noValidate className="space-y-3 rounded-xl border border-borda bg-white p-4">
      <p className="text-sm">{explicacao}</p>
      {erro && <Alerta>{erro}</Alerta>}
      <CampoTexto
        rotulo="Motivo"
        name="motivo"
        autoFocus
        maxLength={MAXIMO_DO_MOTIVO}
        value={motivo}
        onChange={(e) => {
          setMotivo(e.target.value)
          limparErro('motivo')
        }}
        erro={erros.motivo}
        dica={`Fica no registro e não pode ser apagado. ${motivo.length}/${MAXIMO_DO_MOTIVO}`}
      />
      <div className="flex flex-wrap justify-end gap-2">
        <Botao type="button" variante="fantasma" onClick={() => setAberto(false)} disabled={enviando}>
          Cancelar
        </Botao>
        <Botao type="submit" variante={perigo ? 'perigo' : 'primario'} carregando={enviando}>
          {confirmar}
        </Botao>
      </div>
    </form>
  )
}

/** Anterior / Próxima, para as listas paginadas do painel. */
export function Paginas({ pagina, total, irPara }: { pagina: number; total: number; irPara: (pagina: number) => void }) {
  if (total <= 1) return null
  return (
    <nav aria-label="Paginação" className="mt-4 flex items-center justify-between gap-3">
      <Botao variante="secundario" disabled={pagina <= 1} onClick={() => irPara(pagina - 1)}>
        Anterior
      </Botao>
      <span className="text-sm text-tinta-suave tabular-nums">
        Página {pagina} de {total}
      </span>
      <Botao variante="secundario" disabled={pagina >= total} onClick={() => irPara(pagina + 1)}>
        Próxima
      </Botao>
    </nav>
  )
}
