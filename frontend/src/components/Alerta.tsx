import type { ReactNode } from 'react'

interface AlertaProps {
  tipo?: 'erro' | 'info'
  children: ReactNode
}

export function Alerta({ tipo = 'erro', children }: AlertaProps) {
  const erro = tipo === 'erro'
  return (
    <div
      role={erro ? 'alert' : 'status'}
      className={`flex gap-3 rounded-lg border px-4 py-3 text-sm ${
        erro ? 'border-erro/25 bg-erro-claro text-erro' : 'border-azul/20 bg-azul-claro text-tinta'
      }`}
    >
      <svg viewBox="0 0 20 20" className="mt-0.5 size-4 shrink-0" fill="currentColor" aria-hidden="true">
        <path d="M10 1.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17Zm0 4a1 1 0 0 1 1 1v4a1 1 0 1 1-2 0v-4a1 1 0 0 1 1-1Zm0 7.25a1.25 1.25 0 1 1 0 2.5 1.25 1.25 0 0 1 0-2.5Z" />
      </svg>
      <div>{children}</div>
    </div>
  )
}
