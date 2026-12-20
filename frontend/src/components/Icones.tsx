import type { ReactNode, SVGProps } from 'react'

/** Ícones de traço simples (24×24), desenhados para o projeto. Herdam a cor do texto. */
function Icone({ children, className = 'size-5', ...resto }: SVGProps<SVGSVGElement> & { children: ReactNode }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className={className}
      {...resto}
    >
      {children}
    </svg>
  )
}

type P = { className?: string }

export const IconeInicio = (p: P) => (
  <Icone {...p}>
    <path d="M4 10.5 12 4l8 6.5V19a1 1 0 0 1-1 1h-4.5v-5.5h-5V20H5a1 1 0 0 1-1-1z" />
  </Icone>
)

export const IconeExtrato = (p: P) => (
  <Icone {...p}>
    <rect x="5" y="3.5" width="14" height="17" rx="2" />
    <path d="M8.5 8h7M8.5 12h7M8.5 16h4" />
  </Icone>
)

export const IconeTransferir = (p: P) => (
  <Icone {...p}>
    <path d="M4 8h14l-3.5-3.5M20 16H6l3.5 3.5" />
  </Icone>
)

export const IconeSair = (p: P) => (
  <Icone {...p}>
    <path d="M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4M10 16l-4-4 4-4M6 12h10" />
  </Icone>
)

export const IconeOlho = (p: P) => (
  <Icone {...p}>
    <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" />
    <circle cx="12" cy="12" r="3" />
  </Icone>
)

export const IconeOlhoFechado = (p: P) => (
  <Icone {...p}>
    <path d="M4 4l16 16M9.9 5.8A9.6 9.6 0 0 1 12 5.5c6 0 9.5 6.5 9.5 6.5a16 16 0 0 1-2.6 3.4M6.3 7.6C3.9 9.3 2.5 12 2.5 12S6 18.5 12 18.5c1.6 0 3-.4 4.2-1M9.9 10a3 3 0 0 0 4.1 4.1" />
  </Icone>
)

export const IconeEntrada = (p: P) => (
  <Icone {...p}>
    <path d="M17 7 7 17M7 9v8h8" />
  </Icone>
)

export const IconeCheck = (p: P) => (
  <Icone {...p}>
    <path d="M5 12.5 10 17.5 19 7" />
  </Icone>
)

export const IconeSeta = (p: P) => (
  <Icone {...p}>
    <path d="m9 5 7 7-7 7" />
  </Icone>
)

export const IconePessoa = (p: P) => (
  <Icone {...p}>
    <circle cx="12" cy="8" r="4" />
    <path d="M4.5 20.5c.8-3.8 3.8-6 7.5-6s6.7 2.2 7.5 6" />
  </Icone>
)

export const IconeCadeado = (p: P) => (
  <Icone {...p}>
    <rect x="5" y="10.5" width="14" height="10" rx="2" />
    <path d="M8 10.5V8a4 4 0 0 1 8 0v2.5M12 14.5v2" />
  </Icone>
)

export const IconeArquivo = (p: P) => (
  <Icone {...p}>
    <path d="M13.5 3.5H7a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V9zM13.5 3.5V9H19M12 12v5M9.5 14.8 12 17.3l2.5-2.5" />
  </Icone>
)

export const IconeCamera = (p: P) => (
  <Icone {...p}>
    <path d="M4 8.5a2 2 0 0 1 2-2h2l1.5-2.5h5L16 6.5h2a2 2 0 0 1 2 2V17a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z" />
    <circle cx="12" cy="12.5" r="3.5" />
  </Icone>
)

export const IconeChave = (p: P) => (
  <Icone {...p}>
    <circle cx="8" cy="15.5" r="4" />
    <path d="M11 12.5 19.5 4M16 7.5l2.5 2.5M13.5 10l1.8 1.8" />
  </Icone>
)

export const IconeResumo = (p: P) => (
  <Icone {...p}>
    <path d="M4 20h16M7 16.5v-5M12 16.5v-10M17 16.5v-7" />
  </Icone>
)

export const IconeAtualizar = (p: P) => (
  <Icone {...p}>
    <path d="M19.5 12a7.5 7.5 0 1 1-2.2-5.3M19.5 4.5v4h-4" />
  </Icone>
)

export const IconeSino = (p: P) => (
  <Icone {...p}>
    <path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20.5a2.2 2.2 0 0 0 4 0" />
  </Icone>
)

export const IconeEscudo = (p: P) => (
  <Icone {...p}>
    <path d="M12 3.5 19 6v5.5c0 4.3-3 7.6-7 9-4-1.4-7-4.7-7-9V6z" />
    <path d="m9 12 2 2 4-4" />
  </Icone>
)

export const IconeSaida = (p: P) => (
  <Icone {...p}>
    <path d="M7 17 17 7M9 7h8v8" />
  </Icone>
)
