import { useCallback, useState, type ReactNode, type SubmitEvent } from 'react'
import type { Endereco, Perfil } from '../../api/tipos'
import { useAuth } from '../../auth/useAuth'
import { Alerta } from '../../components/Alerta'
import { Botao } from '../../components/Botao'
import { CabecalhoDaPagina } from '../../components/CabecalhoDaPagina'
import { CampoSelecao } from '../../components/CampoSelecao'
import { CampoSenha } from '../../components/CampoSenha'
import { CampoTexto } from '../../components/CampoTexto'
import { Secao } from '../../components/Secao'
import { Spinner } from '../../components/Spinner'
import { useDados } from '../../hooks/useDados'
import { useEnvio } from '../../hooks/useEnvio'
import { formatarCep, formatarTelefone, telefoneValido, UFS } from '../../util/contato'
import { erroNoEmail, erroNoNome } from '../../util/validacao'

type NomeDaSecao = 'nome' | 'email' | 'telefone' | 'endereco'

/** O que todo formulário desta tela recebe: o perfil atual e o que fazer depois de salvar. */
interface FormularioProps {
  perfil: Perfil
  aoSalvar: (novo: Perfil, aviso: string) => void
}

export function DadosPessoais() {
  const { requisitarAutenticado, atualizarUsuario } = useAuth()
  const buscar = useCallback(
    (sinal: AbortSignal) => requisitarAutenticado<Perfil>('/perfil', { signal: sinal }),
    [requisitarAutenticado],
  )
  const busca = useDados(buscar)
  // Depois de salvar, a API já devolve o perfil novo: usamos esse, sem buscar de novo.
  const [salvo, setSalvo] = useState<Perfil | null>(null)
  const perfil = salvo ?? busca.dados

  // A tela guarda qual seção está aberta (e não cada seção), então só pode haver uma.
  const [aberta, setAberta] = useState<NomeDaSecao | null>(null)
  const [aviso, setAviso] = useState<{ secao: NomeDaSecao; texto: string } | null>(null)

  function aoSalvar(secao: NomeDaSecao, novo: Perfil, texto: string) {
    setSalvo(novo)
    setAviso({ secao, texto })
    setAberta(null)
    atualizarUsuario({ nome: novo.nome, email: novo.email }) // o nome também aparece no menu
  }

  /** As props que se repetem em cada seção, montadas num lugar só. */
  function daSecao(secao: NomeDaSecao) {
    return {
      aberta: aberta === secao,
      aviso: aviso?.secao === secao ? aviso.texto : undefined,
      aoAlternar: () => {
        setAberta((atual) => (atual === secao ? null : secao))
        setAviso(null)
      },
    }
  }

  return (
    <div className="mx-auto max-w-2xl px-5 pt-8 sm:px-8 lg:px-0 lg:pt-2">
      <CabecalhoDaPagina titulo="Dados pessoais" voltarPara="/perfil" />

      {perfil ? (
        <div className="mt-6 space-y-5">
          <ul className="divide-y divide-borda overflow-hidden rounded-xl border border-borda bg-white">
            <Secao titulo="Nome" resumo={perfil.nome} {...daSecao('nome')}>
              <FormNome perfil={perfil} aoSalvar={(novo, texto) => aoSalvar('nome', novo, texto)} />
            </Secao>
            <Secao titulo="E-mail" resumo={perfil.email} {...daSecao('email')}>
              <FormEmail perfil={perfil} aoSalvar={(novo, texto) => aoSalvar('email', novo, texto)} />
            </Secao>
            <Secao
              titulo="Telefone"
              resumo={perfil.telefone ? formatarTelefone(perfil.telefone) : 'Não cadastrado'}
              {...daSecao('telefone')}
            >
              <FormTelefone perfil={perfil} aoSalvar={(novo, texto) => aoSalvar('telefone', novo, texto)} />
            </Secao>
            <Secao
              titulo="Endereço"
              resumo={perfil.endereco ? enderecoPorExtenso(perfil.endereco) : 'Não cadastrado'}
              {...daSecao('endereco')}
            >
              <FormEndereco perfil={perfil} aoSalvar={(novo, texto) => aoSalvar('endereco', novo, texto)} />
            </Secao>
          </ul>

          <dl className="grid gap-x-6 gap-y-4 rounded-xl border border-borda bg-white p-5 sm:grid-cols-3">
            <DadoFixo rotulo="CPF" valor={perfil.cpfMascarado} />
            <DadoFixo rotulo="Agência" valor={perfil.agencia} />
            <DadoFixo rotulo="Conta" valor={perfil.conta} />
          </dl>
        </div>
      ) : busca.erro ? (
        <div className="mt-6 rounded-xl border border-borda bg-white p-8 text-center">
          <p className="font-medium">{busca.erro}</p>
          <Botao variante="secundario" onClick={busca.recarregar} className="mt-4">
            Tentar de novo
          </Botao>
        </div>
      ) : (
        <div className="flex justify-center py-16 text-azul" role="status">
          <Spinner className="size-6" />
          <span className="sr-only">Carregando seus dados…</span>
        </div>
      )}
    </div>
  )
}

function DadoFixo({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <div>
      <dt className="text-sm text-tinta-suave">{rotulo}</dt>
      <dd className="mt-0.5 font-medium tabular-nums">{valor}</dd>
    </div>
  )
}

function enderecoPorExtenso(e: Endereco): string {
  const rua = [e.logradouro, e.numero, e.complemento].filter(Boolean).join(', ')
  return `${rua} · ${e.bairro}, ${e.cidade} - ${e.uf} · CEP ${formatarCep(e.cep)}`
}

// ---------- formulários ----------

function FormNome({ perfil, aoSalvar }: FormularioProps) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [nome, setNome] = useState(perfil.nome)

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar({ nome: erroNoNome(nome) }, async () => {
      const novo = await requisitarAutenticado<Perfil>('/perfil', { method: 'PATCH', corpo: { nome } })
      aoSalvar(novo, 'Nome salvo.')
    })
  }

  return (
    <Formulario aoEnviar={aoEnviar} enviando={enviando} erro={erro}>
      <CampoTexto
        rotulo="Nome completo"
        name="nome"
        autoComplete="name"
        autoFocus
        maxLength={120}
        value={nome}
        onChange={(e) => {
          setNome(e.target.value)
          limparErro('nome')
        }}
        erro={erros.nome}
      />
    </Formulario>
  )
}

function FormEmail({ perfil, aoSalvar }: FormularioProps) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [email, setEmail] = useState(perfil.email)
  const [senhaAtual, setSenhaAtual] = useState('')

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    const igual = email.trim().toLowerCase() === perfil.email
    const validacao = {
      email: erroNoEmail(email) ?? (igual ? 'Este já é o seu e-mail.' : undefined),
      senhaAtual: senhaAtual ? undefined : 'Informe a senha atual.',
    }
    void enviar(validacao, async () => {
      const novo = await requisitarAutenticado<Perfil>('/perfil', {
        method: 'PATCH',
        corpo: { email: email.trim(), senhaAtual },
      })
      aoSalvar(novo, 'E-mail salvo. Use o novo e-mail no próximo login.')
    })
  }

  return (
    <Formulario aoEnviar={aoEnviar} enviando={enviando} erro={erro}>
      <CampoTexto
        rotulo="E-mail"
        name="email"
        type="email"
        autoComplete="email"
        autoFocus
        maxLength={254}
        value={email}
        onChange={(e) => {
          setEmail(e.target.value)
          limparErro('email')
        }}
        erro={erros.email}
      />
      <CampoSenha
        rotulo="Senha atual"
        name="senhaAtual"
        autoComplete="current-password"
        value={senhaAtual}
        onChange={(e) => {
          setSenhaAtual(e.target.value)
          limparErro('senhaAtual')
        }}
        erro={erros.senhaAtual}
        dica="O e-mail também é o seu login, por isso pedimos a senha."
      />
    </Formulario>
  )
}

function FormTelefone({ perfil, aoSalvar }: FormularioProps) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [telefone, setTelefone] = useState(formatarTelefone(perfil.telefone ?? ''))

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    const validacao = telefoneValido(telefone) ? undefined : 'Informe o DDD e o número, como (31) 99999-0000.'
    void enviar({ telefone: validacao }, async () => {
      const novo = await requisitarAutenticado<Perfil>('/perfil/telefone', { method: 'PUT', corpo: { telefone } })
      aoSalvar(novo, 'Telefone salvo.')
    })
  }

  function aoExcluir() {
    void enviar({}, async () => {
      await requisitarAutenticado<void>('/perfil/telefone', { method: 'DELETE' })
      aoSalvar({ ...perfil, telefone: null }, 'Telefone excluído.')
    })
  }

  return (
    <Formulario
      aoEnviar={aoEnviar}
      enviando={enviando}
      erro={erro}
      exclusao={perfil.telefone ? { rotulo: 'Excluir telefone', aoExcluir } : undefined}
    >
      <CampoTexto
        rotulo="Telefone"
        name="telefone"
        type="tel"
        autoComplete="tel-national"
        autoFocus
        placeholder="(00) 00000-0000"
        value={telefone}
        onChange={(e) => {
          setTelefone(formatarTelefone(e.target.value))
          limparErro('telefone')
        }}
        erro={erros.telefone}
      />
    </Formulario>
  )
}

const ENDERECO_VAZIO = { cep: '', logradouro: '', numero: '', complemento: '', bairro: '', cidade: '', uf: '' }
type DadosDoEndereco = typeof ENDERECO_VAZIO

function validarEndereco(dados: DadosDoEndereco) {
  const obrigatorio = (valor: string, mensagem: string) => (valor.trim() ? undefined : mensagem)
  return {
    cep: /^\d{5}-\d{3}$/.test(dados.cep) ? undefined : 'Informe os 8 dígitos do CEP.',
    logradouro: obrigatorio(dados.logradouro, 'Informe a rua ou avenida.'),
    numero: obrigatorio(dados.numero, 'Informe o número (ou S/N).'),
    bairro: obrigatorio(dados.bairro, 'Informe o bairro.'),
    cidade: obrigatorio(dados.cidade, 'Informe a cidade.'),
    uf: obrigatorio(dados.uf, 'Escolha o estado.'),
  }
}

function FormEndereco({ perfil, aoSalvar }: FormularioProps) {
  const { requisitarAutenticado } = useAuth()
  const { enviando, erro, erros, enviar, limparErro } = useEnvio()
  const [dados, setDados] = useState<DadosDoEndereco>(() => {
    const atual = perfil.endereco
    return atual ? { ...atual, cep: formatarCep(atual.cep), complemento: atual.complemento ?? '' } : ENDERECO_VAZIO
  })

  /** As props que todo campo do endereço repete: nome, valor, onChange e erro. */
  function campo(nome: keyof DadosDoEndereco, formatar = (texto: string) => texto) {
    return {
      name: nome,
      value: dados[nome],
      erro: erros[nome],
      onChange: (e: { target: { value: string } }) => {
        const valor = formatar(e.target.value)
        setDados((atual) => ({ ...atual, [nome]: valor }))
        limparErro(nome)
      },
    }
  }

  function aoEnviar(evento: SubmitEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar(validarEndereco(dados), async () => {
      const novo = await requisitarAutenticado<Perfil>('/perfil/endereco', { method: 'PUT', corpo: dados })
      aoSalvar(novo, 'Endereço salvo.')
    })
  }

  function aoExcluir() {
    void enviar({}, async () => {
      await requisitarAutenticado<void>('/perfil/endereco', { method: 'DELETE' })
      aoSalvar({ ...perfil, endereco: null }, 'Endereço excluído.')
    })
  }

  return (
    <Formulario
      aoEnviar={aoEnviar}
      enviando={enviando}
      erro={erro}
      exclusao={perfil.endereco ? { rotulo: 'Excluir endereço', aoExcluir } : undefined}
    >
      <div className="grid gap-5 sm:grid-cols-6">
        <CampoTexto
          rotulo="CEP"
          inputMode="numeric"
          autoComplete="postal-code"
          autoFocus
          placeholder="00000-000"
          className="sm:col-span-2"
          {...campo('cep', formatarCep)}
        />
        <CampoTexto
          rotulo="Rua ou avenida"
          autoComplete="address-line1"
          maxLength={150}
          className="sm:col-span-4"
          {...campo('logradouro')}
        />
        <CampoTexto rotulo="Número" maxLength={10} className="sm:col-span-2" {...campo('numero')} />
        <CampoTexto
          rotulo="Complemento (opcional)"
          autoComplete="address-line2"
          maxLength={60}
          className="sm:col-span-4"
          {...campo('complemento')}
        />
        <CampoTexto
          rotulo="Bairro"
          autoComplete="address-level3"
          maxLength={80}
          className="sm:col-span-6"
          {...campo('bairro')}
        />
        <CampoTexto
          rotulo="Cidade"
          autoComplete="address-level2"
          maxLength={80}
          className="sm:col-span-4"
          {...campo('cidade')}
        />
        <CampoSelecao rotulo="Estado" autoComplete="address-level1" className="sm:col-span-2" {...campo('uf')}>
          <option value="">Escolha</option>
          {UFS.map((uf) => (
            <option key={uf}>{uf}</option>
          ))}
        </CampoSelecao>
      </div>
    </Formulario>
  )
}

interface MolduraProps {
  aoEnviar: (evento: SubmitEvent<HTMLFormElement>) => void
  enviando: boolean
  erro: string | null
  /** Só existe quando há algo cadastrado para excluir. */
  exclusao?: { rotulo: string; aoExcluir: () => void }
  children: ReactNode
}

/** A moldura comum aos quatro formulários: aviso de erro, campos e botões. */
function Formulario({ aoEnviar, enviando, erro, exclusao, children }: MolduraProps) {
  const [confirmando, setConfirmando] = useState(false)

  return (
    <form onSubmit={aoEnviar} noValidate className="flex flex-col gap-5">
      {erro && <Alerta>{erro}</Alerta>}
      {children}
      {exclusao && confirmando ? (
        <div className="flex flex-wrap items-center gap-3">
          <Botao type="button" variante="perigo" onClick={exclusao.aoExcluir} carregando={enviando} autoFocus>
            Confirmar exclusão
          </Botao>
          <Botao type="button" variante="secundario" onClick={() => setConfirmando(false)} disabled={enviando}>
            Cancelar
          </Botao>
        </div>
      ) : (
        <div className="flex flex-wrap items-center gap-3">
          <Botao type="submit" carregando={enviando}>
            {enviando ? 'Salvando…' : 'Salvar'}
          </Botao>
          {exclusao && (
            <Botao type="button" variante="fantasma" onClick={() => setConfirmando(true)} disabled={enviando}>
              {exclusao.rotulo}
            </Botao>
          )}
        </div>
      )}
    </form>
  )
}
