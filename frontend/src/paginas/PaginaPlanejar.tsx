import { useEffect, useState } from 'react'
import { Eraser, MapPin } from 'lucide-react'
import { CampoLugar } from '../componentes/CampoLugar'
import { CartaoRota } from '../componentes/CartaoRota'
import { MapaCidade } from '../componentes/MapaCidade'
import { alertaErro, alertaSucesso, alertaAviso } from '../servicos/alertas'
import { identificarPonto, obterRotas, registrarViagem } from '../servicos/api'
import type { Coordenada, Lugar, Modal, RotaComparada } from '../tipos'

export function PaginaPlanejar() {
  const [origem, definirOrigem] = useState<Lugar | null>(null)
  const [destino, definirDestino] = useState<Lugar | null>(null)
  const [alvoClique, definirAlvoClique] = useState<'origem' | 'destino'>('origem')
  const [sustentavelPrimeiro, definirSustentavelPrimeiro] = useState(true)
  const [modalAtivo, definirModalAtivo] = useState<Modal | null>(null)
  const [rotas, definirRotas] = useState<RotaComparada[]>([])

  const trechoInvalido = Boolean(
    origem && destino && origem.lat === destino.lat && origem.lng === destino.lng,
  )

  useEffect(() => {
    if (trechoInvalido) {
      void alertaAviso('Trecho inválido', 'Escolha origem e destino diferentes.')
    }
  }, [trechoInvalido])

  useEffect(() => {
    if (!origem || !destino || (origem.lat === destino.lat && origem.lng === destino.lng)) {
      definirRotas([])
      return
    }
    let ativo = true
    obterRotas(origem, destino, sustentavelPrimeiro)
      .then((resposta) => {
        if (ativo) definirRotas(resposta.rotas)
      })
      .catch((falha: Error) => {
        if (ativo) void alertaErro('Não foi possível comparar as rotas', falha.message)
      })
    return () => {
      ativo = false
    }
  }, [origem, destino, sustentavelPrimeiro])

  async function marcarNoMapa(coordenada: Coordenada) {
    try {
      const { lugar } = await identificarPonto(coordenada[0], coordenada[1])
      if (alvoClique === 'origem') {
        definirOrigem(lugar)
        if (!destino) definirAlvoClique('destino')
      } else {
        definirDestino(lugar)
      }
    } catch (falha) {
      void alertaErro(
        'Não foi possível ler o ponto',
        falha instanceof Error ? falha.message : 'Tente outro local no mapa.',
      )
    }
  }

  async function salvarRota(rota: RotaComparada) {
    if (!origem || !destino) return
    try {
      await registrarViagem(origem, destino, rota.modal)
      void alertaSucesso('Viagem salva', `${rota.rotulo} entrou no painel da semana.`)
    } catch (falha) {
      void alertaErro(
        'Não foi possível salvar',
        falha instanceof Error ? falha.message : 'Tente de novo em instantes.',
      )
    }
  }

  return (
    <div className="page split">
      <section>
        <p className="kicker">Planejar viagem</p>
        <h1>Compare os modos no mesmo trajeto</h1>
        <p className="lede">
          Informe origem e destino em Recife, Olinda ou Jaboatão dos Guararapes. Em Recife, a
          pé e a bicicleta perdem prioridade em bairros com histórico elevado de sinistros.
        </p>
        <form className="plan-form" onSubmit={(evento) => evento.preventDefault()}>
          <CampoLugar
            rotulo="Origem"
            valor={origem}
            ativo={alvoClique === 'origem'}
            aoFocar={() => definirAlvoClique('origem')}
            aoEscolher={definirOrigem}
          />
          <CampoLugar
            rotulo="Destino"
            valor={destino}
            ativo={alvoClique === 'destino'}
            aoFocar={() => definirAlvoClique('destino')}
            aoEscolher={definirDestino}
          />
          <button
            type="button"
            className="btn quiet"
            disabled={!origem && !destino}
            onClick={() => {
              definirOrigem(null)
              definirDestino(null)
              definirModalAtivo(null)
              definirAlvoClique('origem')
            }}
          >
            <Eraser size={16} aria-hidden="true" />
            Limpar origem e destino
          </button>
          <p className="map-hint">
            <MapPin size={16} aria-hidden="true" />
            Clique no mapa para marcar a {alvoClique}.
          </p>
          <label className="check">
            <input
              type="checkbox"
              checked={sustentavelPrimeiro}
              onChange={(evento) => definirSustentavelPrimeiro(evento.target.checked)}
            />
            Mais sustentável primeiro (menor CO₂)
          </label>
        </form>
        <div className="cards">
          {rotas.map((rota) => (
            <CartaoRota
              key={rota.modal}
              rota={rota}
              selecionado={modalAtivo === rota.modal}
              aoSelecionar={() => definirModalAtivo(rota.modal)}
              aoSalvar={() => void salvarRota(rota)}
            />
          ))}
        </div>
      </section>
      <aside className="atlas" aria-label="Mapa da rota">
        <MapaCidade
          origem={origem ? [origem.lat, origem.lng] : undefined}
          destino={destino ? [destino.lat, destino.lng] : undefined}
          nomeOrigem={origem?.nome}
          nomeDestino={destino?.nome}
          rotas={rotas.map((rota) => ({ modal: rota.modal, trajeto: rota.trajeto }))}
          modalAtivo={modalAtivo}
          aoClicar={(coordenada) => void marcarNoMapa(coordenada)}
        />
        <p className="map-cap">
          {rotas.some((rota) => rota.fonte === 'google')
            ? 'Traçado e tempo calculados pela Routes API. O CO₂ segue os fatores do UrbaMove.'
            : 'Busque um endereço ou clique no mapa para marcar o ponto.'}
        </p>
      </aside>
    </div>
  )
}
