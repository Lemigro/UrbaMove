export type TipoAlerta = 'sucesso' | 'erro' | 'aviso'

export type Alerta = {
  id: number
  tipo: TipoAlerta
  titulo: string
  texto?: string
  duracaoMs: number
}

const DURACAO: Record<TipoAlerta, number> = {
  sucesso: 3200,
  aviso: 4000,
  erro: 5000,
}

type Ouvinte = (alerta: Alerta) => void

const ouvintes = new Set<Ouvinte>()
let proximoId = 1

export function escutarAlertas(ouvinte: Ouvinte) {
  ouvintes.add(ouvinte)
  return () => {
    ouvintes.delete(ouvinte)
  }
}

function emitir(tipo: TipoAlerta, titulo: string, texto?: string) {
  const alerta: Alerta = {
    id: proximoId++,
    tipo,
    titulo,
    texto,
    duracaoMs: DURACAO[tipo],
  }
  ouvintes.forEach((ouvinte) => ouvinte(alerta))
}

export function alertaSucesso(titulo: string, texto?: string) {
  emitir('sucesso', titulo, texto)
}

export function alertaErro(titulo: string, texto?: string) {
  emitir('erro', titulo, texto)
}

export function alertaAviso(titulo: string, texto?: string) {
  emitir('aviso', titulo, texto)
}
