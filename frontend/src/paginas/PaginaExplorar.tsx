import { Bike, Bus, ShieldAlert, TrainFront } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { MapaCidade } from '../componentes/MapaCidade'
import { useCatalogo } from '../contexto/Catalogo'
import { alertaErro } from '../servicos/alertas'
import { obterRiscoMapa } from '../servicos/api'
import type { GeoJsonRisco } from '../tipos'

const CORES = {
  bicicleta: '#1d6fd6',
  metro: '#123a63',
  onibus: '#0e8f86',
}

export function PaginaExplorar() {
  const { camadas } = useCatalogo()
  const [mostrarBicicleta, definirMostrarBicicleta] = useState(true)
  const [mostrarMetro, definirMostrarMetro] = useState(true)
  const [mostrarOnibus, definirMostrarOnibus] = useState(false)
  const [mostrarSeguranca, definirMostrarSeguranca] = useState(true)
  const [riscoMapa, definirRiscoMapa] = useState<GeoJsonRisco | null>(null)

  useEffect(() => {
    let ativo = true
    obterRiscoMapa()
      .then((dados) => {
        if (ativo) definirRiscoMapa(dados)
      })
      .catch((falha: Error) => {
        if (ativo) void alertaErro('Camada de segurança', falha.message)
      })
    return () => {
      ativo = false
    }
  }, [])

  const sobreposicoes = useMemo(
    () =>
      camadas
        .filter((camada) => {
          if (camada.tipo === 'bicicleta') return mostrarBicicleta
          if (camada.tipo === 'metro') return mostrarMetro
          return mostrarOnibus
        })
        .map((camada) => ({
          id: camada.id,
          cor: CORES[camada.tipo],
          tipo: camada.tipo,
          trajetos: camada.trajetos,
          pontos: camada.pontos,
        })),
    [camadas, mostrarBicicleta, mostrarMetro, mostrarOnibus],
  )

  return (
    <div className="page split">
      <section>
        <p className="kicker">Explorar a cidade</p>
        <h1>Infraestrutura e segurança</h1>
        <p className="lede">
          Ciclovias, metrô e ônibus da região, mais o mapa de risco viário de Recife (histórico de
          sinistros — ODS 3.6). Clique num bairro colorido para ver o detalhe.
        </p>
        <fieldset className="layers">
          <legend>Camadas</legend>
          <label className="check">
            <input
              type="checkbox"
              checked={mostrarSeguranca}
              onChange={(evento) => definirMostrarSeguranca(evento.target.checked)}
            />
            <ShieldAlert size={16} aria-hidden="true" />
            Segurança viária (Recife)
          </label>
          <label className="check">
            <input
              type="checkbox"
              checked={mostrarBicicleta}
              onChange={(evento) => definirMostrarBicicleta(evento.target.checked)}
            />
            <Bike size={16} aria-hidden="true" />
            Ciclovias
          </label>
          <label className="check">
            <input
              type="checkbox"
              checked={mostrarMetro}
              onChange={(evento) => definirMostrarMetro(evento.target.checked)}
            />
            <TrainFront size={16} aria-hidden="true" />
            Eixos de metrô
          </label>
          <label className="check">
            <input
              type="checkbox"
              checked={mostrarOnibus}
              onChange={(evento) => definirMostrarOnibus(evento.target.checked)}
            />
            <Bus size={16} aria-hidden="true" />
            Pontos de ônibus
          </label>
        </fieldset>
        {mostrarSeguranca ? (
          <p className="hint">
            Verde = risco baixo · amarelo = médio · vermelho = alto (sinistros 2024). Só Recife.
          </p>
        ) : null}
        {mostrarOnibus ? (
          <p className="hint">Aproxime o mapa (zoom 14+) para ver as paradas.</p>
        ) : null}
        <ul className="layer-list">
          {camadas.map((camada) => (
            <li key={camada.id}>
              <strong>{camada.nome}</strong>
              <span>{camada.detalhe}</span>
            </li>
          ))}
          <li>
            <strong>Segurança viária</strong>
            <span>
              {riscoMapa
                ? `${riscoMapa.features.length} bairros · ${riscoMapa.fonte ?? 'CTTU Recife'}`
                : 'Carregando histórico de sinistros…'}
            </span>
          </li>
        </ul>
      </section>
      <aside className="atlas" aria-label="Mapa da infraestrutura">
        <MapaCidade
          sobreposicoes={sobreposicoes}
          riscoMapa={mostrarSeguranca ? riscoMapa : null}
        />
      </aside>
    </div>
  )
}
