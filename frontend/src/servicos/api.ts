import type {
  Catalogo,
  Clima,
  GeoJsonRisco,
  HorarioDia,
  Lugar,
  Modal,
  PreferenciaRota,
  RespostaClima,
  RespostaImpacto,
  RotaComparada,
} from '../tipos'
import { lerIdentidade } from './sessao'

async function pedirJson<T>(caminho: string, opcoes?: RequestInit): Promise<T> {
  const identidade = lerIdentidade()
  const resposta = await fetch(caminho, {
    ...opcoes,
    headers: {
      'Content-Type': 'application/json',
      ...(identidade ? { 'X-Perfil-Email': identidade.email } : {}),
      ...(opcoes?.headers ?? {}),
    },
  })
  const corpo = (await resposta.json().catch(() => ({}))) as T & { erro?: string }
  if (!resposta.ok) {
    throw new Error(corpo.erro ?? `Falha na API (${resposta.status}).`)
  }
  return corpo
}

export function obterRiscoMapa(): Promise<GeoJsonRisco> {
  return pedirJson<GeoJsonRisco>('/api/risco-mapa')
}

export function obterCatalogo(): Promise<Catalogo> {
  return pedirJson<Catalogo>('/api/catalogo')
}

export function buscarLugares(consulta: string): Promise<{ lugares: Lugar[] }> {
  const params = new URLSearchParams({ q: consulta })
  return pedirJson(`/api/lugares?${params.toString()}`)
}

export function identificarPonto(lat: number, lng: number): Promise<{ lugar: Lugar }> {
  const params = new URLSearchParams({ lat: String(lat), lng: String(lng) })
  return pedirJson(`/api/ponto?${params.toString()}`)
}

export function obterRotas(
  origem: Lugar,
  destino: Lugar,
  opcoes: {
    horario: HorarioDia
    clima: Clima
    preferencia: PreferenciaRota
  },
): Promise<{ rotas: RotaComparada[] }> {
  return pedirJson('/api/rotas', {
    method: 'POST',
    body: JSON.stringify({
      origem,
      destino,
      horario: opcoes.horario,
      clima: opcoes.clima,
      preferencia: opcoes.preferencia,
    }),
  })
}

export function obterClimaAtual(lat?: number, lng?: number): Promise<RespostaClima> {
  const params = new URLSearchParams()
  if (lat != null && lng != null) {
    params.set('lat', String(lat))
    params.set('lng', String(lng))
  }
  const query = params.toString()
  return pedirJson<RespostaClima>(query ? `/api/clima?${query}` : '/api/clima')
}

export function obterImpacto(): Promise<RespostaImpacto> {
  return pedirJson<RespostaImpacto>('/api/impacto')
}

export function atualizarIdentidade(nome: string, email: string): Promise<RespostaImpacto> {
  return pedirJson<RespostaImpacto>('/api/perfil', {
    method: 'PATCH',
    headers: { 'X-Perfil-Email': email },
    body: JSON.stringify({ nome, email }),
  })
}

export function atualizarMetaSemanal(metaSemanalKg: number): Promise<RespostaImpacto> {
  return pedirJson<RespostaImpacto>('/api/perfil', {
    method: 'PATCH',
    body: JSON.stringify({ metaSemanalKg }),
  })
}

export function registrarViagem(origem: Lugar, destino: Lugar, modal: Modal): Promise<RespostaImpacto> {
  return pedirJson<RespostaImpacto>('/api/viagens', {
    method: 'POST',
    body: JSON.stringify({ origem, destino, modal }),
  })
}

export function editarViagem(
  id: string,
  origemNome: string,
  destinoNome: string,
): Promise<RespostaImpacto> {
  return pedirJson<RespostaImpacto>(`/api/viagens/${id}`, {
    method: 'PATCH',
    body: JSON.stringify({ origemNome, destinoNome }),
  })
}

export function removerViagem(id: string): Promise<RespostaImpacto> {
  return pedirJson<RespostaImpacto>(`/api/viagens/${id}`, {
    method: 'DELETE',
  })
}
