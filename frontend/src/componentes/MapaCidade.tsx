import { divIcon, type PathOptions } from 'leaflet'
import { Fragment, useEffect, useMemo, useState } from 'react'
import {
  MapContainer,
  Marker,
  Polyline,
  Popup,
  TileLayer,
  CircleMarker,
  GeoJSON,
  useMap,
  useMapEvents,
} from 'react-leaflet'
import { useCatalogo } from '../contexto/Catalogo'
import type { Coordenada, GeoJsonRisco, Modal, NivelRisco } from '../tipos'
import { COR_MODAL } from '../tipos'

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
const PINO_USUARIO = pino('#e67e22')

const COR_RISCO: Record<NivelRisco, string> = {
  baixo: '#1f9d55',
  medio: '#d4a017',
  alto: '#c0392b',
}

const CARTO_KEY = (import.meta.env.VITE_CARTO_API_KEY as string | undefined)?.trim()
const TILE_CARTO =
  'https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png'
const TILE_OSM = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png'

const camadaBase = CARTO_KEY
  ? {
      url: `${TILE_CARTO}?key=${encodeURIComponent(CARTO_KEY)}`,
      attribution:
        '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> &copy; <a href="https://carto.com/attributions">CARTO</a>',
    }
  : {
      url: TILE_OSM,
      attribution:
        '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }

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
  riscoMapa?: GeoJsonRisco | null
  posicaoUsuario?: Coordenada | null
  seguirUsuario?: boolean
  aoClicar?: (coordenada: Coordenada) => void
}

function estiloRisco(nivel: NivelRisco | undefined): PathOptions {
  const cor = COR_RISCO[nivel ?? 'medio'] ?? COR_RISCO.medio
  return {
    color: cor,
    weight: 1,
    opacity: 0.85,
    fillColor: cor,
    fillOpacity: 0.38,
  }
}

function CamadaRisco({ dados }: { dados: GeoJsonRisco }) {
  const data = useMemo(() => dados as unknown as GeoJSON.FeatureCollection, [dados])
  return (
    <GeoJSON
      key={`risco-${dados.features.length}`}
      data={data}
      style={(feature) =>
        estiloRisco((feature?.properties as { nivel?: NivelRisco } | null)?.nivel)
      }
      onEachFeature={(feature, layer) => {
        const p = (feature.properties ?? {}) as {
          nome?: string
          nivel?: string
          total?: number
          pedestre?: number
          ciclista?: number
          alertaAtivo?: boolean
        }
        const alerta = p.alertaAtivo ? '<br/>Alerta para modos ativos (pé/bike).' : ''
        layer.bindPopup(
          `<strong>${p.nome ?? 'Bairro'}</strong><br/>` +
            `Risco: ${p.nivel ?? '—'} · ${p.total ?? 0} sinistros (2024)<br/>` +
            `Pedestre: ${p.pedestre ?? 0} · Ciclista: ${p.ciclista ?? 0}${alerta}`,
        )
      }}
    />
  )
}

function AjustarVisao({ empacotado }: { empacotado: string }) {
  const mapa = useMap()
  const { cidade } = useCatalogo()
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

function SeguirUsuario({
  posicao,
  ativo,
}: {
  posicao: Coordenada | null | undefined
  ativo: boolean
}) {
  const mapa = useMap()
  useEffect(() => {
    if (!ativo || !posicao) return
    mapa.panTo(posicao, { animate: true })
  }, [mapa, posicao, ativo])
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
  riscoMapa = null,
  posicaoUsuario = null,
  seguirUsuario = false,
  aoClicar,
}: PropriedadesMapa) {
  const { cidade } = useCatalogo()
  const limites: Coordenada[] = []
  if (origem) limites.push(origem)
  if (destino) limites.push(destino)
  for (const rota of rotas) limites.push(...rota.trajeto)
  if (posicaoUsuario && !seguirUsuario) limites.push(posicaoUsuario)

  return (
    <MapContainer
      className={aoClicar ? 'map map-clicavel' : 'map'}
      center={cidade.centro}
      zoom={cidade.zoom}
      scrollWheelZoom
      preferCanvas
    >
      <TileLayer attribution={camadaBase.attribution} url={camadaBase.url} />
      <AjustarVisao empacotado={JSON.stringify(limites)} />
      <SeguirUsuario posicao={posicaoUsuario} ativo={seguirUsuario} />
      {aoClicar ? <CliqueNoMapa aoClicar={aoClicar} /> : null}
      {riscoMapa ? <CamadaRisco dados={riscoMapa} /> : null}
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
      {posicaoUsuario ? (
        <Marker position={posicaoUsuario} icon={PINO_USUARIO}>
          <Popup>Você está aqui</Popup>
        </Marker>
      ) : null}
    </MapContainer>
  )
}
