import type { Lugar, RotaComparada } from '../tipos'

export type ViagemAtiva = {
  origem: Lugar
  destino: Lugar
  rota: RotaComparada
}

const CHAVE = 'urbamove.viagem-ativa'

export function gravarViagemAtiva(viagem: ViagemAtiva): void {
  sessionStorage.setItem(CHAVE, JSON.stringify(viagem))
}

export function lerViagemAtiva(): ViagemAtiva | null {
  const bruto = sessionStorage.getItem(CHAVE)
  if (!bruto) return null
  try {
    return JSON.parse(bruto) as ViagemAtiva
  } catch {
    return null
  }
}

export function limparViagemAtiva(): void {
  sessionStorage.removeItem(CHAVE)
}
