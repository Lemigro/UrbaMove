/**
 * Agrega sinistros CTTU Recife 2024 por bairro e grava um JSON compacto
 * para o comparador de rotas (risco viário, ODS 3.6).
 */
import { mkdir, writeFile } from 'node:fs/promises'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const SAIDA = join(dirname(fileURLToPath(import.meta.url)), '../src/main/resources/mapas/risco-viario-bairros.json')
const RESOURCE = '87ac4237-f5f9-44d2-bcf1-927aaa0a2d31'
const URL = 'https://dados.recife.pe.gov.br/api/3/action/datastore_search'

function numero(valor) {
  if (valor == null || valor === '') return 0
  const n = Number(String(valor).replace(',', '.'))
  return Number.isFinite(n) ? n : 0
}

function chaveBairro(nome) {
  return String(nome ?? '')
    .normalize('NFD')
    .replace(/\p{M}+/gu, '')
    .toUpperCase()
    .replace(/\s+/g, ' ')
    .trim()
}

function ativo(registro) {
  const tipo = String(registro.tipo ?? '')
  return (
    numero(registro.pedestre) > 0 ||
    numero(registro.ciclista) > 0 ||
    /atropela/i.test(tipo)
  )
}

async function baixar() {
  const registros = []
  let offset = 0
  const limite = 5000
  while (true) {
    const url = `${URL}?resource_id=${RESOURCE}&limit=${limite}&offset=${offset}`
    const resposta = await fetch(url, { headers: { 'User-Agent': 'UrbaMove/1.0 (projeto academico)' } })
    if (!resposta.ok) throw new Error('CKAN ' + resposta.status)
    const json = await resposta.json()
    const lote = json?.result?.records ?? []
    registros.push(...lote)
    const total = json?.result?.total ?? registros.length
    offset += lote.length
    console.log('sinistros', registros.length, '/', total)
    if (lote.length === 0 || registros.length >= total) break
  }
  return registros
}

const registros = await baixar()
const porBairro = new Map()
for (const registro of registros) {
  const chave = chaveBairro(registro.bairro)
  if (!chave) continue
  const atual = porBairro.get(chave) ?? {
    nome: String(registro.bairro).trim(),
    total: 0,
    ativos: 0,
    pedestre: 0,
    ciclista: 0,
    fatais: 0,
  }
  atual.total += 1
  if (ativo(registro)) atual.ativos += 1
  if (numero(registro.pedestre) > 0) atual.pedestre += 1
  if (numero(registro.ciclista) > 0) atual.ciclista += 1
  atual.fatais += numero(registro.vitimasfatais) > 0 ? 1 : 0
  porBairro.set(chave, atual)
}

const totais = [...porBairro.values()].map((b) => b.total).sort((a, b) => a - b)
function percentil(lista, p) {
  if (lista.length === 0) return 0
  const i = Math.min(lista.length - 1, Math.floor((lista.length - 1) * p))
  return lista[i]
}
const p33 = percentil(totais, 0.33)
const p66 = percentil(totais, 0.66)

function nivel(bairro) {
  if (bairro.total >= p66) return 'alto'
  if (bairro.total >= p33) return 'medio'
  return 'baixo'
}

const bairros = {}
for (const [chave, dados] of porBairro) {
  const nv = nivel(dados)
  bairros[chave] = {
    ...dados,
    nivel: nv,
    alertaAtivo: nv === 'alto' && (dados.ativos >= 10 || dados.fatais >= 2),
  }
}

const saida = {
  fonte: 'Histórico de sinistros de trânsito em Recife (2024)',
  ano: 2024,
  recorte: 'O indicador cobre Recife. Olinda e Jaboatão ainda não entram nesta classificação.',
  limiares: { medioAPartirDe: p33, altoAPartirDe: p66 },
  bairros,
}

await mkdir(dirname(SAIDA), { recursive: true })
await writeFile(SAIDA, JSON.stringify(saida))
const contagem = { baixo: 0, medio: 0, alto: 0 }
let alertas = 0
for (const b of Object.values(bairros)) {
  contagem[b.nivel]++
  if (b.alertaAtivo) alertas++
}
console.log('bairros', Object.keys(bairros).length, contagem, 'alertaAtivo', alertas, 'limiares', p33, p66)
console.log('gravado', SAIDA)
