import type { Coordenada } from '../tipos'

const RAIO_TERRA_M = 6_371_000

/** Distância em metros entre dois pontos (Haversine). */
export function distanciaMetros(a: Coordenada, b: Coordenada): number {
  const paraRad = (graus: number) => (graus * Math.PI) / 180
  const dLat = paraRad(b[0] - a[0])
  const dLng = paraRad(b[1] - a[1])
  const lat1 = paraRad(a[0])
  const lat2 = paraRad(b[0])
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLng / 2) ** 2
  return 2 * RAIO_TERRA_M * Math.asin(Math.min(1, Math.sqrt(h)))
}

/** Índice do ponto do trajeto mais próximo da posição atual. */
export function indiceMaisProximo(trajeto: Coordenada[], posicao: Coordenada): number {
  if (trajeto.length === 0) return 0
  let melhor = 0
  let menor = Number.POSITIVE_INFINITY
  for (let i = 0; i < trajeto.length; i += 1) {
    const d = distanciaMetros(posicao, trajeto[i])
    if (d < menor) {
      menor = d
      melhor = i
    }
  }
  return melhor
}

export function formatarDistancia(metros: number): string {
  if (metros < 1000) return `${Math.round(metros)} m`
  return `${(metros / 1000).toFixed(1).replace('.', ',')} km`
}
