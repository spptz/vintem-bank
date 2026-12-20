import { Component, type ReactNode } from 'react'
import { Botao } from './Botao'

/**
 * Segura um erro que aconteça ao desenhar as telas de dentro. Sem isto, o React desmonta o site inteiro e
 * sobra uma página em branco, sem explicação.
 *
 * É a única classe do projeto: o React só oferece esse recurso (getDerivedStateFromError) em classes,
 * não existe um hook equivalente. Para voltar ao normal ao mudar de tela, quem usa passa uma `key`.
 */
export class LimiteDeErro extends Component<{ children: ReactNode }, { quebrou: boolean }> {
  state = { quebrou: false }

  static getDerivedStateFromError() {
    return { quebrou: true }
  }

  render() {
    if (!this.state.quebrou) return this.props.children
    return (
      <div role="alert" className="mx-5 mt-8 rounded-xl border border-borda bg-white p-8 text-center sm:mx-8 lg:mx-0 lg:mt-2">
        <p className="font-medium">Não conseguimos mostrar esta tela</p>
        <p className="mt-1 text-sm text-tinta-suave">Pode ser uma atualização do site em andamento. Recarregue em alguns instantes.</p>
        <Botao onClick={() => window.location.reload()} className="mt-4">
          Recarregar
        </Botao>
      </div>
    )
  }
}
