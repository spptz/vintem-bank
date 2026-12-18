interface LogoProps {
  /** Use sobre fundos escuros (marinho). */
  claro?: boolean
  className?: string
}

/** Moeda cobre com um "V": a marca do Vintém Bank. */
export function Logo({ claro = false, className = '' }: LogoProps) {
  return (
    <span className={`inline-flex items-center gap-2.5 ${className}`}>
      <svg viewBox="0 0 32 32" className="size-8 shrink-0" aria-hidden="true">
        <circle cx="16" cy="16" r="15" fill="#C98A55" />
        <circle cx="16" cy="16" r="11.5" fill="none" stroke="#0F2747" strokeOpacity=".3" strokeWidth="1.5" />
        <path
          d="M10.5 10.5 16 22l5.5-11.5"
          fill="none"
          stroke="#0F2747"
          strokeWidth="3"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
      <span className={`font-titulo text-xl tracking-[-0.015em] ${claro ? 'text-white' : 'text-marinho'}`}>
        <span className="font-bold">Vintém</span> <span className="font-normal">Bank</span>
      </span>
    </span>
  )
}
