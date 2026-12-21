import { useState, type ReactNode } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../../auth/useAuth'
import { IconeArquivo, IconeCadeado, IconeChave, IconeEscudo, IconePessoa, IconeSair, IconeSeta } from '../../components/Icones'
import { EditorDeFoto } from './EditorDeFoto'

/** /perfil — quem é a pessoa, a conta dela e o menu das telas de cadastro e segurança. */
export function Perfil() {
  const { estado, sair } = useAuth()
  const [saindo, setSaindo] = useState(false)
  if (estado.fase !== 'autenticado') return null
  const { usuario, conta } = estado

  async function aoSair() {
    setSaindo(true)
    await sair()
  }

  return (
    <div className="mx-auto max-w-2xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <section className="rounded-2xl bg-marinho p-6 text-white sm:p-8">
        <EditorDeFoto nome={usuario.nome}>
          <h1 className="text-2xl font-semibold break-words">{usuario.nome}</h1>
          <p className="mt-1 text-sm text-sobre-marinho tabular-nums">
            Agência {conta.agencia} · Conta {conta.numero}
          </p>
        </EditorDeFoto>
      </section>

      <nav aria-label="Opções do perfil" className="mt-6 space-y-3">
        <Opcao
          para="/perfil/dados"
          icone={<IconePessoa />}
          titulo="Dados pessoais"
          descricao="Nome, e-mail, telefone e endereço"
        />
        <Opcao
          para="/perfil/pix"
          icone={<IconeChave />}
          titulo="Pix e limites"
          descricao="Suas chaves e quanto você pode transferir"
        />
        <Opcao
          para="/perfil/seguranca"
          icone={<IconeCadeado />}
          titulo="Segurança"
          descricao="Alterar a senha e sair dos outros dispositivos"
        />
        <Opcao
          para="/perfil/privacidade"
          icone={<IconeArquivo />}
          titulo="Privacidade"
          descricao="Baixar meus dados e encerrar a conta"
        />
        {/* No celular, a barra de baixo já está cheia: a administração fica aqui. */}
        {usuario.admin && (
          <Opcao para="/admin" icone={<IconeEscudo />} titulo="Administração" descricao="Contas, bloqueios, estornos e o registro" />
        )}
      </nav>

      {/* No desktop, o Sair já está no menu lateral. */}
      <button
        type="button"
        onClick={aoSair}
        disabled={saindo}
        className="mt-6 flex h-12 w-full items-center justify-center gap-2 rounded-lg font-semibold text-azul hover:bg-azul-claro disabled:opacity-60 lg:hidden"
      >
        <IconeSair />
        {saindo ? 'Saindo…' : 'Sair da conta'}
      </button>
    </div>
  )
}

interface OpcaoProps {
  para: string
  icone: ReactNode
  titulo: string
  descricao: string
}

function Opcao({ para, icone, titulo, descricao }: OpcaoProps) {
  return (
    <Link
      to={para}
      className="flex items-center gap-4 rounded-xl border border-borda bg-white p-4 transition-colors hover:border-azul/40"
    >
      <span className="grid size-11 shrink-0 place-items-center rounded-full bg-azul-claro text-azul">{icone}</span>
      <span className="min-w-0 flex-1">
        <span className="block font-semibold">{titulo}</span>
        <span className="block text-sm text-tinta-suave">{descricao}</span>
      </span>
      <IconeSeta className="size-5 shrink-0 text-tinta-suave" />
    </Link>
  )
}
