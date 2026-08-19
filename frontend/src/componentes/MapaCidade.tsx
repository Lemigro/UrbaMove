import { divIcon } from 'leaflet'
import { Fragment, useEffect, useState } from 'react'
import {
  MapContainer,
  Marker,
  Polyline,
  Popup,
  TileLayer,
  CircleMarker,
  useMap,
  useMapEvents,
} from 'react-leaflet'
import { usarCatalogo } from '../contexto/Catalogo'
import type { Coordenada, Modal } from '../tipos'

const COR_MODAL: Record<Modal, string> = {
  pe: '#0e8f86',
  bicicleta: '#1d6fd6',
  coletivo: '#123a63',
  carro: '#b42318',
}

function pino(cor: string) {
  return divIcon({
    className: 'pino-mapa',
    html: `<span style="background:${cor}"></span>`,
    iconSize: [22, 32],
    iconAnchor: [11, 30],
    popupAnchor: [0, -28],
  })
}

const PINO_ORIGEM = pino('#123a63')
const PINO_DESTINO = pino('#0e8f86')

export type Sobreposicao = {
  id: string
  cor: string
  tipo?: 'bicicleta' | 'metro' | 'onibus'
  trajetos?: Coordenada[][]
  pontos?: { nome: string; lat: number; lng: number }[]
}

type PropriedadesMapa = {
  origem?: Coordenada
  destino?: Coordenada
  nomeOrigem?: string
  nomeDestino?: string
  rotas?: { modal: Modal; trajeto: Coordenada[] }[]
  modalAtivo?: Modal | null
  sobreposicoes?: Sobreposicao[]
  aoClicar?: (coordenada: Coordenada) => void
}

function AjustarVisao({ empacotado }: { empacotado: string }) {
  const mapa = useMap()
  const { cidade } = usarCatalogo()
  useEffect(() => {
    const pontos = JSON.parse(empacotado) as Coordenada[]
    if (pontos.length < 2) {
      if (pontos.length === 1) mapa.setView(pontos[0], 15)
      else mapa.setView(cidade.centro, cidade.zoom)
      return
    }
    mapa.fitBounds(pontos, { padding: [36, 36], maxZoom: 15 })
  }, [mapa, empacotado, cidade.centro, cidade.zoom])
  return null
}

function PontosCamada({ camada }: { camada: Sobreposicao }) {
  const mapa = useMap()
  const [zoom, definirZoom] = useState(mapa.getZoom())
  useMapEvents({
    zoomend() {
      definirZoom(mapa.getZoom())
    },
  })
  const minimo = camada.tipo === 'onibus' ? 14 : 0
  if (zoom < minimo || !camada.pontos?.length) return null
  return (
    <>
      {camada.pontos.map((ponto, indice) => (
        <CircleMarker
          key={`${camada.id}-${indice}`}
          center={[ponto.lat, ponto.lng]}
          radius={camada.tipo === 'onibus' ? 5 : 7}
          pathOptions={{ color: camada.cor, fillColor: camada.cor, fillOpacity: 0.9 }}
        >
          <Popup>{ponto.nome}</Popup>
        </CircleMarker>
      ))}
    </>
  )
}

function CliqueNoMapa({ aoClicar }: { aoClicar: (coordenada: Coordenada) => void }) {
  useMapEvents({
    click(evento) {
      aoClicar([evento.latlng.lat, evento.latlng.lng])
    },
  })
  return null
}

export function MapaCidade({
  origem,
  destino,
  nomeOrigem,
  nomeDestino,
  rotas = [],
  modalAtivo = null,
  sobreposicoes = [],
  aoClicar,
}: PropriedadesMapa) {
  const { cidade } = usarCatalogo()
  const limites: Coordenada[] = []
  if (origem) limites.push(origem)
  if (destino) limites.push(destino)
  for (const rota of rotas) limites.push(...rota.trajeto)

  return (
    <MapContainer
      className={aoClicar ? 'map map-clicavel' : 'map'}
      center={cidade.centro}
      zoom={cidade.zoom}
      scrollWheelZoom
      preferCanvas
    >
      <TileLayer
        attribution='&copy; OpenStreetMap &copy; <a href="https://carto.com/attributions">CARTO</a>'
        url="https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png"
      />
      <AjustarVisao empacotado={JSON.stringify(limites)} />
      {aoClicar ? <CliqueNoMapa aoClicar={aoClicar} /> : null}
      {sobreposicoes.map((camada) => (
        <Fragment key={camada.id}>
          {(camada.trajetos ?? []).map((linha, indice) => (
            <Polyline
              key={`${camada.id}-linha-${indice}`}
              positions={linha}
              pathOptions={{ color: camada.cor, weight: 4, opacity: 0.75 }}
            />
          ))}
          <PontosCamada camada={camada} />
        </Fragment>
      ))}
      {rotas.map((rota) => {
        const ativo = !modalAtivo || modalAtivo === rota.modal
        return (
          <Polyline
            key={rota.modal}
            positions={rota.trajeto}
            pathOptions={{
              color: COR_MODAL[rota.modal],
              weight: ativo ? 6 : 3,
              opacity: ativo ? 0.9 : 0.25,
            }}
          />
        )
      })}
      {origem ? (
        <Marker position={origem} icon={PINO_ORIGEM}>
          <Popup>{nomeOrigem ?? 'Origem'}</Popup>
        </Marker>
      ) : null}
      {destino ? (
        <Marker position={destino} icon={PINO_DESTINO}>
          <Popup>{nomeDestino ?? 'Destino'}</Popup>
        </Marker>
      ) : null}
    </MapContainer>
  )
}
