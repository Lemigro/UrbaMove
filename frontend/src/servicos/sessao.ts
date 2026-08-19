export type Identidade = {
  nome: string
  email: string
}

const CHAVE = 'urbamove.identidade'

export function lerIdentidade(): Identidade | null {
  try {
    const bruto = localStorage.getItem(CHAVE)
    if (!bruto) {
      return null
    }
    const lido = JSON.parse(bruto) as Partial<Identidade>
    const nome = typeof lido.nome === 'string' ? lido.nome.trim() : ''
    const email = typeof lido.email === 'string' ? lido.email.trim() : ''
    if (nome.length < 2 || !email.includes('@')) {
      return null
    }
    return { nome, email }
  } catch {
    return null
  }
}

export function gravarIdentidade(valor: Identidade) {
  localStorage.setItem(CHAVE, JSON.stringify(valor))
}

export function limparIdentidade() {
  localStorage.removeItem(CHAVE)
}
