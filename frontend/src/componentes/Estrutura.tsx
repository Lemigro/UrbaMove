import { BarChart3, House, Info, LogOut, Map, Menu, Route, Target, X } from 'lucide-react'
import { useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { ProvedorCatalogo } from '../contexto/Catalogo'
import { useIdentidade } from '../contexto/Identidade'

function Marca({ classe = '' }: { classe?: string }) {
  return (
    <NavLink to="/" className={classe ? `brand ${classe}` : 'brand'}>
      <img className="brand-logo" src="/logo-icone.svg" alt="" width={28} height={30} />
      <span>
        Urba<span className="brand-move">Move</span>
      </span>
    </NavLink>
  )
}

const LINKS_NAV = [
  { para: '/', rotulo: 'Início', Icone: House },
  { para: '/planejar', rotulo: 'Planejar', Icone: Route },
  { para: '/explorar', rotulo: 'Explorar', Icone: Map },
  { para: '/impacto', rotulo: 'Impacto', Icone: BarChart3 },
  { para: '/ods', rotulo: 'ODS', Icone: Target },
  { para: '/transparencia', rotulo: 'Metodologia', Icone: Info },
]

export function Estrutura() {
  const { identidade, sair } = useIdentidade()
  const navegar = useNavigate()
  const local = useLocation()
  const [menuAberto, definirMenuAberto] = useState(false)

  useEffect(() => {
    if (!identidade) {
      navegar('/entrar', { replace: true, state: { de: local.pathname } })
    }
  }, [identidade, local.pathname, navegar])

  useEffect(() => {
    definirMenuAberto(false)
  }, [local.pathname])

  useEffect(() => {
    function fecharComEsc(evento: KeyboardEvent) {
      if (evento.key === 'Escape') {
        definirMenuAberto(false)
      }
    }
    window.addEventListener('keydown', fecharComEsc)
    return () => window.removeEventListener('keydown', fecharComEsc)
  }, [])

  useEffect(() => {
    document.body.style.overflow = menuAberto ? 'hidden' : ''
    return () => {
      document.body.style.overflow = ''
    }
  }, [menuAberto])

  if (!identidade) {
    return null
  }

  const primeiroNome = identidade.nome.split(/\s+/)[0]

  return (
    <div className={menuAberto ? 'shell com-menu' : 'shell'}>
      <a className="skip" href="#conteudo">
        Ir para o conteúdo
      </a>
      <button
        type="button"
        className="menu-fundo"
        aria-label="Fechar menu"
        tabIndex={menuAberto ? 0 : -1}
        onClick={() => definirMenuAberto(false)}
      />
      <aside className="sidebar" id="menu-lateral">
        <div className="sidebar-topo">
          <Marca />
          <button
            type="button"
            className="menu-botao"
            aria-label="Fechar menu"
            onClick={() => definirMenuAberto(false)}
          >
            <X size={20} aria-hidden="true" />
          </button>
        </div>
        <nav className="nav" aria-label="Principal">
          {LINKS_NAV.map((link) => (
            <NavLink
              key={link.para}
              to={link.para}
              end={link.para === '/'}
              className={({ isActive }) => (isActive ? 'nav-link on' : 'nav-link')}
            >
              <link.Icone size={18} aria-hidden="true" />
              {link.rotulo}
            </NavLink>
          ))}
        </nav>
        <div className="sessao">
          <NavLink to="/entrar" className="sessao-nome" title={identidade.email}>
            Olá, {primeiroNome}
          </NavLink>
          <button
            type="button"
            className="sessao-sair"
            onClick={() => {
              sair()
              navegar('/entrar', { replace: true })
            }}
          >
            <LogOut size={16} aria-hidden="true" />
            Sair
          </button>
        </div>
      </aside>
      <div className="corpo">
        <header className="top">
          <button
            type="button"
            className="menu-botao"
            aria-expanded={menuAberto}
            aria-controls="menu-lateral"
            onClick={() => definirMenuAberto(true)}
          >
            <Menu size={22} aria-hidden="true" />
            <span className="sr-only">Abrir menu</span>
          </button>
          <Marca classe="top-marca" />
        </header>
        <main id="conteudo" className="main">
          <ProvedorCatalogo>
            <Outlet />
          </ProvedorCatalogo>
        </main>
        <footer className="foot">
          <span>UrbaMove · Agenda 2030 · ODS 11, 13 e 3</span>
          <span>Corredor Alto da Sé (Olinda) → Igreja da Piedade</span>
        </footer>
      </div>
    </div>
  )
}
