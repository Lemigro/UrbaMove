/**
 * Baixa camadas do OpenStreetMap (Overpass) para Recife, Olinda e Jaboatão
 * dos Guararapes e grava GeoJSON em src/main/resources/mapas/.
 */
import { mkdir, writeFile } from 'node:fs/promises'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const RAIZ = join(dirname(fileURLToPath(import.meta.url)), '..')
const SAIDA = join(RAIZ, 'src/main/resources/mapas')
const BBOX = '-8.24,-35.12,-7.94,-34.80'
const ENDPOINTS = [
  'https://overpass-api.de/api/interpreter',
  'https://overpass.kumi.systems/api/interpreter',
]

async function overpass(consulta) {
  let ultimoErro
  for (const url of ENDPOINTS) {
    try {
      const resposta = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
          'User-Agent': 'UrbaMove/1.0 (projeto academico)',
        },
        body: `data=${encodeURIComponent(consulta)}`,
      })
      if (!resposta.ok) {
        ultimoErro = new Error(`${url} -> ${resposta.status}`)
        continue
      }
      return await resposta.json()
    } catch (erro) {
      ultimoErro = erro
    }
  }
  throw ultimoErro
}

function simplificar(coords, minGraus = 0.00018) {
  if (coords.length <= 2) return coords
  const saida = [coords[0]]
  for (let i = 1; i < coords.length - 1; i++) {
    const [lng, lat] = coords[i]
    const [plng, plat] = saida[saida.length - 1]
    if (Math.abs(lng - plng) >= minGraus || Math.abs(lat - plat) >= minGraus) {
      saida.push(coords[i])
    }
  }
  saida.push(coords[coords.length - 1])
  return saida
}

function geomWay(elemento) {
  const pts = (elemento.geometry ?? [])
    .filter((p) => p && Number.isFinite(p.lat) && Number.isFinite(p.lon))
    .map((p) => [p.lon, p.lat])
  return pts.length >= 2 ? simplificar(pts) : null
}

function linhasDeRelacao(elemento) {
  const linhas = []
  for (const membro of elemento.members ?? []) {
    if (membro.type !== 'way' || !membro.geometry) continue
    const pts = membro.geometry
      .filter((p) => p && Number.isFinite(p.lat) && Number.isFinite(p.lon))
      .map((p) => [p.lon, p.lat])
    const simples = pts.length >= 2 ? simplificar(pts) : null
    if (simples) linhas.push(simples)
  }
  return linhas
}

function featureLinha(coords, propriedades) {
  return {
    type: 'Feature',
    properties: propriedades,
    geometry: { type: 'LineString', coordinates: coords },
  }
}

function featurePonto(lng, lat, propriedades) {
  return {
    type: 'Feature',
    properties: propriedades,
    geometry: { type: 'Point', coordinates: [lng, lat] },
  }
}

function colecao(features) {
  return { type: 'FeatureCollection', features }
}

async function ciclovias() {
  const dados = await overpass(`
[out:json][timeout:90];
(
  way["highway"="cycleway"](${BBOX});
  way["cycleway"="lane"](${BBOX});
  way["cycleway"="track"](${BBOX});
  way["cycleway"="opposite_lane"](${BBOX});
);
out geom;
`)
  const features = []
  for (const el of dados.elements ?? []) {
    const coords = geomWay(el)
    if (!coords) continue
    features.push(
      featureLinha(coords, {
        nome: el.tags?.name ?? el.tags?.['cycleway:name'] ?? 'Ciclovia',
      }),
    )
  }
  return features
}

async function metro() {
  const dados = await overpass(`
[out:json][timeout:90];
(
  relation["route"="subway"](${BBOX});
  relation["route"="light_rail"](${BBOX});
  way["railway"="subway"](${BBOX});
  way["railway"="light_rail"](${BBOX});
  node["station"="subway"](${BBOX});
  node["railway"="station"]["subway"="yes"](${BBOX});
  node["railway"="station"]["station"="subway"](${BBOX});
  node["railway"="station"]["network"~"Metrorec|CBTU|Metrô",i](${BBOX});
  node["railway"="station"]["operator"~"Metrorec|CBTU",i](${BBOX});
  node["railway"="halt"]["subway"="yes"](${BBOX});
);
out geom;
`)
  const features = []
  const estacoes = new Set()
  for (const el of dados.elements ?? []) {
    if (el.type === 'node' && Number.isFinite(el.lat) && Number.isFinite(el.lon)) {
      const nome = el.tags?.name ?? el.tags?.['name:pt'] ?? 'Estação'
      const chave = `${nome}|${el.lat.toFixed(5)}|${el.lon.toFixed(5)}`
      if (estacoes.has(chave)) continue
      estacoes.add(chave)
      features.push(featurePonto(el.lon, el.lat, { nome }))
      continue
    }
    if (el.type === 'relation') {
      for (const linha of linhasDeRelacao(el)) {
        features.push(featureLinha(linha, { nome: el.tags?.name ?? 'Metrô / VLT' }))
      }
      continue
    }
    const coords = geomWay(el)
    if (coords) {
      features.push(featureLinha(coords, { nome: el.tags?.name ?? 'Metrô / VLT' }))
    }
  }
  return features.filter(
    (f) => f.geometry.type === 'Point' || manterLinhaMetro(f.properties.nome),
  )
}

function manterLinhaMetro(nome = '') {
  if (/Ramal Werneck/i.test(nome)) return true
  if (nome.includes('Recife --> Camaragibe')) return true
  if (nome.includes('Recife - Jaboatão')) return true
  if (nome.includes('Recife → Cajueiro Seco')) return true
  if (nome === 'VLT Cabo - Cajueiro Seco' || nome === 'VLT Cajueiro Seco–Cabo') return true
  if (nome.includes('Cajueiro Seco --> Curado')) return true
  return false
}

async function onibus() {
  const dados = await overpass(`
[out:json][timeout:120];
(
  node["highway"="bus_stop"](${BBOX});
  node["amenity"="bus_station"](${BBOX});
  node["public_transport"="station"]["bus"="yes"](${BBOX});
  node["public_transport"="stop_position"]["bus"="yes"](${BBOX});
);
out body;
`)
  const features = []
  const vistos = new Set()
  for (const el of dados.elements ?? []) {
    if (el.type !== 'node' || !Number.isFinite(el.lat) || !Number.isFinite(el.lon)) continue
    const nome = (el.tags?.name ?? el.tags?.['name:pt'] ?? '').trim()
    if (!nome || /^ponto de ônibus$/i.test(nome) || /^\d+$/.test(nome)) continue
    const chave = `${el.lat.toFixed(5)}|${el.lon.toFixed(5)}`
    if (vistos.has(chave)) continue
    vistos.add(chave)
    features.push(featurePonto(el.lon, el.lat, { nome }))
  }
  return features
}

function resumo(nome, features) {
  const pontos = features.filter((f) => f.geometry.type === 'Point').length
  const linhas = features.filter((f) => f.geometry.type === 'LineString').length
  console.log(`${nome}: ${linhas} linhas, ${pontos} pontos`)
}

await mkdir(SAIDA, { recursive: true })

console.log('Baixando ciclovias...')
const ciclo = await ciclovias()
resumo('ciclovias', ciclo)
await writeFile(join(SAIDA, 'ciclovias.geojson'), JSON.stringify(colecao(ciclo)))

console.log('Baixando metrô...')
const metroFeats = await metro()
resumo('metro', metroFeats)
await writeFile(join(SAIDA, 'metro.geojson'), JSON.stringify(colecao(metroFeats)))

console.log('Baixando ônibus...')
const bus = await onibus()
resumo('onibus', bus)
await writeFile(join(SAIDA, 'onibus.geojson'), JSON.stringify(colecao(bus)))

console.log('Pronto em', SAIDA)
