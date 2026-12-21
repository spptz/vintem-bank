import type { ReactNode } from 'react'
import type { Comprovante, Titular } from '../api/tipos'
import { formatarDataHoraCompleta, formatarMoeda } from '../util/formato'
import { IconeCheck, IconeEntrada, IconeTransferir } from './Icones'

/**
 * Comprovante de uma transação. Usado ao abrir um lançamento do extrato
 * e no fim de uma transferência ou depósito.
 */
interface CartaoComprovanteProps {
  comprovante: Comprovante
  titulo?: string
  /** Logo depois da operação: ícone de "feito" em verde. */
  sucesso?: boolean
}

export function CartaoComprovante({ comprovante, titulo, sucesso = false }: CartaoComprovanteProps) {
  const deposito = comprovante.tipo === 'DEPOSITO'
  const pix = comprovante.tipo === 'TRANSFERENCIA' && comprovante.viaPix
  const estorno = comprovante.tipo === 'ESTORNO'

  return (
    <article className="overflow-hidden rounded-xl border border-borda bg-white">
      <header className="border-b border-dashed border-borda px-6 pt-7 pb-6 text-center">
        <span
          className={`mx-auto grid size-12 place-items-center rounded-full ${
            sucesso ? 'bg-verde/10 text-verde' : 'bg-azul-claro text-azul'
          }`}
        >
          {sucesso ? (
            <IconeCheck className="size-6" />
          ) : deposito ? (
            <IconeEntrada className="size-6" />
          ) : (
            <IconeTransferir className="size-6" />
          )}
        </span>
        <h2 className="mt-3 text-lg font-semibold">{titulo ?? (deposito ? 'Depósito' : estorno ? 'Estorno' : pix ? 'Pix' : 'Transferência')}</h2>
        <p className="mt-2 font-titulo text-4xl font-semibold tracking-[-0.015em]">{formatarMoeda(comprovante.valor)}</p>
        <p className="mt-2 text-sm text-tinta-suave">{formatarDataHoraCompleta(comprovante.dataHora)}</p>
        {comprovante.tipo !== 'DEPOSITO' && comprovante.estorno && (
          <p className="mt-4 rounded-lg bg-cobre-claro px-4 py-3 text-sm">
            Esta transferência foi estornada em {formatarDataHoraCompleta(comprovante.estorno.dataHora)}: o valor voltou
            para quem enviou.
          </p>
        )}
        {comprovante.tipo !== 'DEPOSITO' && comprovante.comentario && (
          <p className="mt-4 rounded-lg bg-fundo px-4 py-3 text-sm break-words italic">“{comprovante.comentario}”</p>
        )}
      </header>

      <div className="space-y-6 px-6 py-6">
        {/* Graças ao `tipo`, o TypeScript sabe quais campos existem em cada ramo. */}
        {comprovante.tipo !== 'DEPOSITO' ? (
          <>
            {/* No estorno, quem devolve é quem tinha recebido a transferência. */}
            <Parte titulo={estorno ? 'Quem devolveu' : 'Quem enviou'} titular={comprovante.origem} />
            <Parte titulo={estorno ? 'Quem recebeu de volta' : 'Quem recebeu'} titular={comprovante.destino} />
          </>
        ) : (
          <Secao titulo="Conta que recebeu">
            <Dado rotulo="Instituição" valor="Vintém Bank" />
            <Dado rotulo="Conta" valor={comprovante.conta} />
            {comprovante.saldoApos !== undefined && (
              <Dado rotulo="Saldo depois do depósito" valor={formatarMoeda(comprovante.saldoApos)} />
            )}
          </Secao>
        )}

        <Secao titulo="Transação">
          <Dado rotulo="Identificador" valor={String(comprovante.transacaoId)} />
          <Dado
            rotulo="Tipo"
            valor={
              deposito
                ? 'Depósito (simulado)'
                : estorno
                  ? `Estorno da transação ${comprovante.estornoDe}`
                  : pix
                    ? 'Pix (simulado)'
                    : 'Transferência entre contas'
            }
          />
        </Secao>
      </div>
    </article>
  )
}

function Parte({ titulo, titular }: { titulo: string; titular: Titular }) {
  return (
    <Secao titulo={titulo}>
      <Dado rotulo="Nome" valor={titular.nome} />
      <Dado rotulo="CPF" valor={titular.cpfMascarado} />
      <Dado rotulo="Instituição" valor={titular.instituicao} />
      <Dado rotulo="Agência e conta" valor={`${titular.agencia} · ${titular.conta}`} />
    </Secao>
  )
}

function Secao({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <section>
      <h3 className="text-xs font-semibold tracking-wide text-tinta-suave uppercase">{titulo}</h3>
      <dl className="mt-2 divide-y divide-borda">{children}</dl>
    </section>
  )
}

function Dado({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <div className="flex justify-between gap-4 py-2 text-sm">
      <dt className="text-tinta-suave">{rotulo}</dt>
      <dd className="text-right font-medium tabular-nums">{valor}</dd>
    </div>
  )
}
