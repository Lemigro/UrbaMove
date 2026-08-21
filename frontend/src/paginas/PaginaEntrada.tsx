import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { usarIdentidade } from '../contexto/Identidade'
import { alertaErro } from '../servicos/alertas'
import { atualizarIdentidade } from '../servicos/api'

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function PaginaEntrada() {
  const { identidade, lembrar } = usarIdentidade()
  const navegar = useNavigate()
  const local = useLocation()
  const destino = (local.state as { de?: string } | null)?.de
  const [nome, definirNome] = useState(identidade?.nome ?? '')
  const [email, definirEmail] = useState(identidade?.email ?? '')
  const [enviando, definirEnviando] = useState(false)

  async function enviar(evento: FormEvent) {
    evento.preventDefault()
    const nomeLimpo = nome.trim()
    const emailLimpo = email.trim().toLowerCase()
    if (nomeLimpo.length < 2) {
      void alertaErro('Nome incompleto', 'Informe seu nome.')
      return
    }
    if (!EMAIL.test(emailLimpo)) {
      void alertaErro('E-mail inválido', 'Informe um e-mail válido.')
      return
    }

    definirEnviando(true)
    try {
      await atualizarIdentidade(nomeLimpo, emailLimpo)
      lembrar({ nome: nomeLimpo, email: emailLimpo })
      navegar(destino && destino !== '/entrar' ? destino : '/', { replace: true })
    } catch (falha) {
      const mensagem = falha instanceof Error ? falha.message : 'Não foi possível entrar.'
      void alertaErro('Não foi possível entrar', mensagem)
    } finally {
      definirEnviando(false)
    }
  }

  return (
    <div className="shell entrada-shell">
      <main className="main entrada-main">
        <form className="card entrada-card" onSubmit={enviar}>
          <h1 className="entrada-marca">
            <img
              className="entrada-logo-icone"
              src="/logo-icone.svg"
              alt=""
              width={240}
              height={260}
            />
            <span className="entrada-logo-nome" aria-label="UrbaMove">
              Urba<span className="brand-move">Move</span>
            </span>
            <span className="entrada-logo-tag">Mobilidade urbana sustentável</span>
          </h1>
          <label>
            Nome
            <input
              type="text"
              name="nome"
              autoComplete="name"
              maxLength={80}
              required
              value={nome}
              onChange={(evento) => definirNome(evento.target.value)}
            />
          </label>
          <label>
            E-mail
            <input
              type="email"
              name="email"
              autoComplete="email"
              maxLength={120}
              required
              value={email}
              onChange={(evento) => definirEmail(evento.target.value)}
            />
          </label>
          <button className="btn" type="submit" disabled={enviando}>
            {enviando ? 'Entrando…' : identidade ? 'Continuar' : 'Entrar'}
          </button>
        </form>
      </main>
    </div>
  )
}
