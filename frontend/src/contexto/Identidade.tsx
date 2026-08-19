import { createContext, useContext, useMemo, useState, type ReactNode } from 'react'
import { gravarIdentidade, lerIdentidade, limparIdentidade, type Identidade } from '../servicos/sessao'

type Contexto = {
  identidade: Identidade | null
  lembrar: (valor: Identidade) => void
  sair: () => void
}

const ContextoIdentidade = createContext<Contexto | null>(null)

export function ProvedorIdentidade({ children }: { children: ReactNode }) {
  const [identidade, definirIdentidade] = useState<Identidade | null>(() => lerIdentidade())

  const valor = useMemo<Contexto>(
    () => ({
      identidade,
      lembrar(proximo) {
        gravarIdentidade(proximo)
        definirIdentidade(proximo)
      },
      sair() {
        limparIdentidade()
        definirIdentidade(null)
      },
    }),
    [identidade],
  )

  return <ContextoIdentidade.Provider value={valor}>{children}</ContextoIdentidade.Provider>
}

export function usarIdentidade(): Contexto {
  const contexto = useContext(ContextoIdentidade)
  if (!contexto) {
    throw new Error('usarIdentidade precisa estar dentro de ProvedorIdentidade.')
  }
  return contexto
}
