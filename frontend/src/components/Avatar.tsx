/** "Maria da Silva" -> "MS": a primeira letra do primeiro e do último nome. */
function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/)
  const ultima = partes.length > 1 ? partes[partes.length - 1] : ''
  // [...texto][0] pega a primeira letra mesmo quando ela ocupa mais de uma posição na string.
  return [partes[0], ultima].map((p) => [...p][0] ?? '').join('').toUpperCase()
}

interface AvatarProps {
  nome: string
  /** Endereço da foto; sem ela, aparecem as iniciais. */
  foto?: string | null
  className?: string
}

/** Círculo com a foto ou as iniciais. É decorativo: o nome sempre aparece por escrito ao lado. */
export function Avatar({ nome, foto, className = 'size-10 text-sm' }: AvatarProps) {
  if (foto) return <img src={foto} alt="" className={`shrink-0 rounded-full object-cover ${className}`} />
  return (
    <span
      aria-hidden="true"
      className={`grid shrink-0 place-items-center rounded-full bg-cobre font-titulo font-semibold text-marinho-profundo ${className}`}
    >
      {iniciais(nome)}
    </span>
  )
}
