/**
 * Cruza bairros oficiais do Recife (GeoJSON) com risco-viario-bairros.json
 * e gera uma camada compacta para o mapa (segurança / ODS 3.6).
 */
import { readFile, writeFile } from 'node:fs/promises'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const aqui = dirname(fileURLToPath(import.meta.url))
const GEO = join(aqui, 'bairros-do-recife.geojson')
const RISCO = join(aqui, '../src/main/resources/mapas/risco-viario-bairros.json')
const SAIDA = join(aqui, '../src/main/resources/mapas/risco-viario-camada.geojson')

function chave(nome) {
  return String(nome ?? '')
    .normalize('NFD')
    .replace(/\p{M}+/gu, '')
    .toUpperCase()
    .replace(/\s+/g, ' ')
    .trim()
}

function simplificarAnel(anel, passo = 3) {
  if (!Array.isArray(anel) || anel.length < 4) return anel
  const out = []
  for (let i = 0; i < anel.length; i++) {
    if (i === 0 || i === anel.length - 1 || i % passo === 0) out.push(anel[i])
  }
  const primeiro = out[0]
  const ultimo = out[out.length - 1]
  if (primeiro[0] !== ultimo[0] || primeiro[1] !== ultimo[1]) out.push(primeiro)
  return out
}

function simplificarGeom(geom) {
  if (!geom) return geom
  if (geom.type === 'Polygon') {
    return { type: 'Polygon', coordinates: geom.coordinates.map((anel) => simplificarAnel(anel, 4)) }
  }
  if (geom.type === 'MultiPolygon') {
    return {
      type: 'MultiPolygon',
      coordinates: geom.coordinates.map((poly) => poly.map((anel) => simplificarAnel(anel, 4))),
    }
  }
  return geom
}

const geo = JSON.parse(await readFile(GEO, 'utf8'))
const risco = JSON.parse(await readFile(RISCO, 'utf8'))
const bairros = risco.bairros ?? {}

const features = []
let batidos = 0
for (const feature of geo.features ?? []) {
  const nomeOficial = feature.properties?.EBAIRRNOMEOF || feature.properties?.EBAIRRNOME || ''
  const k = chave(feature.properties?.EBAIRRNOME || nomeOficial)
  const dado = bairros[k]
  if (!dado) continue
  batidos++
  features.push({
    type: 'Feature',
    properties: {
      nome: dado.nome,
      nivel: dado.nivel,
      total: dado.total,
      ativos: dado.ativos,
      pedestre: dado.pedestre,
      ciclista: dado.ciclista,
      fatais: dado.fatais,
      alertaAtivo: Boolean(dado.alertaAtivo),
    },
    geometry: simplificarGeom(feature.geometry),
  })
}

const saida = {
  type: 'FeatureCollection',
  fonte: risco.fonte,
  ano: risco.ano,
  recorte: risco.recorte,
  features,
}

await writeFile(SAIDA, JSON.stringify(saida))
console.log('features', features.length, 'batidos', batidos, 'bytes', Buffer.byteLength(JSON.stringify(saida)))
