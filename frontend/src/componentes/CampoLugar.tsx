import { MapPin, Search, X } from 'lucide-react'
import { useEffect, useId, useState } from 'react'
import { buscarLugares } from '../servicos/api'
import type { Lugar } from '../tipos'

type Propriedades = {
  rotulo: string
  valor: Lugar | null
  aoEscolher: (lugar: Lugar | null) => void
  ativo?: boolean
  aoFocar?: () => void
}

export function CampoLugar({ rotulo, valor, aoEscolher, ativo = false, aoFocar }: Propriedades) {
  const id = useId()
  const [texto, definirTexto] = useState(valor?.nome ?? '')
  const [sugestoes, definirSugestoes] = useState<Lugar[]>([])
  const [aberto, definirAberto] = useState(false)
  const [erroBusca, definirErroBusca] = useState<string | null>(null)
  const [buscando, definirBuscando] = useState(false)

  useEffect(() => {
    definirTexto(valor?.nome ?? '')
  }, [valor])

  useEffect(() => {
    const termo = texto.trim()
    if (valor && termo === valor.nome) {
      definirSugestoes([])
      definirErroBusca(null)
      definirBuscando(false)
      return
    }
    if (termo.length < 3) {
      definirSugestoes([])
      definirErroBusca(null)
      definirBuscando(false)
      return
    }
    let ativoBusca = true
    definirBuscando(true)
    const espera = window.setTimeout(() => {
      buscarLugares(termo)
        .then((resposta) => {
          if (!ativoBusca) return
          definirSugestoes(resposta.lugares)
          definirErroBusca(
            resposta.lugares.length === 0
              ? 'Nenhum endereço no corredor Alto da Sé (Olinda) → Piedade para esse termo.'
              : null,
          )
          definirAberto(true)
          definirBuscando(false)
        })
        .catch((falha: Error) => {
          if (!ativoBusca) return
          definirSugestoes([])
          definirErroBusca(
            falha.message.includes('Failed to fetch') || falha.message.includes('Network')
              ? 'API indisponível. Confira se o backend está rodando na porta 3333.'
              : falha.message || 'Não foi possível buscar o endereço.',
          )
          definirAberto(true)
          definirBuscando(false)
        })
    }, 400)
    return () => {
      ativoBusca = false
      window.clearTimeout(espera)
    }
  }, [texto, valor])

  return (
    <label className={ativo ? 'campo-lugar on' : 'campo-lugar'}>
      {rotulo}
      <span className="campo-lugar-caixa">
        <Search size={16} aria-hidden="true" />
        <input
          id={id}
          type="search"
          autoComplete="off"
          placeholder="Endereço no corredor Alto da Sé (Olinda) → Piedade"
          value={texto}
          onChange={(evento) => {
            definirTexto(evento.target.value)
            if (valor) aoEscolher(null)
          }}
          onFocus={() => aoFocar?.()}
        />
        {texto ? (
          <button
            type="button"
            className="campo-lugar-limpar"
            aria-label={`Limpar ${rotulo.toLowerCase()}`}
            onClick={() => {
              aoEscolher(null)
              definirTexto('')
              definirSugestoes([])
              definirErroBusca(null)
              definirAberto(false)
            }}
          >
            <X size={16} />
          </button>
        ) : null}
      </span>
      {aberto && sugestoes.length > 0 ? (
        <ul className="campo-lugar-lista" role="listbox">
          {sugestoes.map((lugar) => (
            <li key={lugar.id}>
              <button
                type="button"
                onClick={() => {
                  aoEscolher(lugar)
                  definirTexto(lugar.nome)
                  definirSugestoes([])
                  definirErroBusca(null)
                  definirAberto(false)
                }}
              >
                <MapPin size={16} aria-hidden="true" />
                <span>
                  <strong>{lugar.nome}</strong>
                  {lugar.bairro || lugar.cidade ? (
                    <em>{[lugar.bairro, lugar.cidade].filter(Boolean).join(' · ')}</em>
                  ) : null}
                </span>
              </button>
            </li>
          ))}
        </ul>
      ) : null}
      {aberto && sugestoes.length === 0 && (erroBusca || buscando) ? (
        <p className="campo-lugar-vazio" role="status">
          {buscando ? 'Buscando…' : erroBusca}
        </p>
      ) : null}
    </label>
  )
}
