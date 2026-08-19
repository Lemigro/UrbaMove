export type Modal = 'pe' | 'bicicleta' | 'coletivo' | 'carro'

export type CodigoOds = '3' | '7' | '9' | '10' | '11' | '13'

export type Coordenada = [number, number]

export type Lugar = {
  id: string
  nome: string
  bairro: string
  cidade?: string
  lat: number
  lng: number
  metro?: boolean
  ciclovia?: boolean
}

export type SeloOds = {
  codigo: CodigoOds
  meta: string
}

export type RotaComparada = {
  modal: Modal
  rotulo: string
  km: number
  minutos: number
  custoBrl: number
  co2g: number
  calorias: number
  trajeto: Coordenada[]
  selos: SeloOds[]
  notas: string[]
  acessivel: boolean
  fonte: 'google' | 'simulacao'
  riscoViario?: {
    nivel: 'baixo' | 'medio' | 'alto' | 'indisponivel'
    inviavel: boolean
    resumo: string
    bairros: string[]
  }
}

export type ViagemSalva = {
  id: string
  em: string
  origemNome?: string
  destinoNome?: string
  origemId?: string
  destinoId?: string
  modal: Modal
  km: number
  co2g: number
  co2CarroG: number
  calorias: number
  custoBrl: number
}

export type Perfil = {
  nome?: string
  email?: string
  metaSemanalKg: number
  viagens: ViagemSalva[]
}

export type ConteudoOds = {
  codigo: CodigoOds
  nome: string
  cor: string
  papel: 'principal' | 'apoio'
  resumo: string
  metas: { id: string; titulo: string; como: string }[]
}

export type CamadaMapa = {
  id: string
  tipo: 'bicicleta' | 'metro' | 'onibus'
  nome: string
  detalhe: string
  trajetos?: Coordenada[][]
  pontos?: { nome: string; lat: number; lng: number }[]
}

export type Cidade = {
  nome: string
  centro: Coordenada
  zoom: number
  hubColetivo: Coordenada
  municipios?: string[]
}

export type Fatores = {
  co2GPorKm: Record<Modal, number>
  kcalPorKm: Record<Modal, number>
  velocidadeKmh: Record<Modal, number>
  custoBrl: Record<Modal, { fixo: number; porKm: number }>
  fatorRede: Record<Modal, number>
}

export type Catalogo = {
  cidade: Cidade
  ods: ConteudoOds[]
  camadas: CamadaMapa[]
  fatores: Fatores
  googleRotas: boolean
}

export type EstatisticasSemana = {
  viagens: ViagemSalva[]
  kgEvitado: number
  kmAtivos: number
  viagensColetivo: number
}

export type RespostaImpacto = {
  perfil: Perfil
  estatisticas: EstatisticasSemana
}
