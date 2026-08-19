import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { alertaErro } from '../servicos/alertas'
import { obterCatalogo } from '../servicos/api'
import type { Catalogo } from '../tipos'

const ContextoCatalogo = createContext<Catalogo | null>(null)

export function ProvedorCatalogo({ children }: { children: ReactNode }) {
  const [catalogo, definirCatalogo] = useState<Catalogo | null>(null)
  const [erro, definirErro] = useState('')

  useEffect(() => {
    obterCatalogo()
      .then(definirCatalogo)
      .catch(() => {
        const mensagem = 'Não foi possível conectar ao servidor. Tente novamente em instantes.'
        definirErro(mensagem)
        void alertaErro('Serviço indisponível', mensagem)
      })
  }, [])

  if (erro) {
    return (
      <div className="page">
        <p className="lede">Não foi possível carregar os dados da cidade. Tente novamente em instantes.</p>
      </div>
    )
  }

  if (!catalogo) {
    return (
      <div className="page">
        <p className="lede">Carregando Recife, Olinda e Jaboatão…</p>
      </div>
    )
  }

  return <ContextoCatalogo.Provider value={catalogo}>{children}</ContextoCatalogo.Provider>
}

export function usarCatalogo(): Catalogo {
  const catalogo = useContext(ContextoCatalogo)
  if (!catalogo) {
    throw new Error('usarCatalogo precisa estar dentro de ProvedorCatalogo.')
  }
  return catalogo
}
