import { Bike, Bus, TrainFront } from 'lucide-react'
import { useMemo, useState } from 'react'
import { MapaCidade } from '../componentes/MapaCidade'
import { usarCatalogo } from '../contexto/Catalogo'

const CORES = {
  bicicleta: '#1d6fd6',
  metro: '#123a63',
  onibus: '#0e8f86',
}

export function PaginaExplorar() {
  const { camadas } = usarCatalogo()
  const [mostrarBicicleta, definirMostrarBicicleta] = useState(true)
  const [mostrarMetro, definirMostrarMetro] = useState(true)
  const [mostrarOnibus, definirMostrarOnibus] = useState(false)

  const sobreposicoes = useMemo(
    () =>
      camadas.filter((camada) => {
        if (camada.tipo === 'bicicleta') return mostrarBicicleta
        if (camada.tipo === 'metro') return mostrarMetro
        return mostrarOnibus
      }).map((camada) => ({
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
        <h1>Infraestrutura da região</h1>
        <p className="lede">
          Visualize ciclovias, eixos de metrô e pontos de ônibus em Recife, Olinda e Jaboatão
          dos Guararapes para planejar deslocamentos mais seguros e sustentáveis.
        </p>
        <fieldset className="layers">
          <legend>Camadas</legend>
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
        </ul>
      </section>
      <aside className="atlas">
        <MapaCidade sobreposicoes={sobreposicoes} />
      </aside>
    </div>
  )
}
