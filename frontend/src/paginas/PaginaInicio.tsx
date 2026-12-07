import { BookOpen, Route, Target } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useCatalogo } from '../contexto/Catalogo'
import { useIdentidade } from '../contexto/Identidade'

const PASSOS = [
  {
    n: '01',
    titulo: 'Fixe o corredor',
    texto: 'Alto da Sé (Olinda) → Igreja da Piedade: o grafo acadêmico cobre esse trecho.',
  },
  {
    n: '02',
    titulo: 'Compare os modos',
    texto: 'Dijkstra monta o caminho; a pé, bike, ônibus, BRT, metrô, app, elétrico e carro entram no ranking.',
  },
  {
    n: '03',
    titulo: 'Veja o selo ODS',
    texto: 'Cada alternativa aponta uma meta da Agenda 2030 — 11.2, 13.3, 3.6 e afins.',
  },
]

export function PaginaInicio() {
  const { ods } = useCatalogo()
  const { identidade } = useIdentidade()
  const odsPrincipais = ods.filter((item) => item.papel === 'principal')
  const primeiroNome = identidade?.nome.split(/\s+/)[0]

  return (
    <div className="page">
      <section className="hero">
        <p className="kicker">Mobilidade urbana · Agenda 2030</p>
        <h1>
          {primeiroNome ? `${primeiroNome}, escolha o deslocamento.` : 'Escolha o deslocamento.'}{' '}
          Veja o efeito nos ODS.
        </h1>
        <p className="lede">
          O UrbaMove compara a pé, bicicleta, ônibus, BRT, metrô, app, carro elétrico e carro no
          corredor Alto da Sé (Olinda) → Igreja da Piedade, com caminho mínimo via Dijkstra/A* no grafo do trecho.
          A preferência aplica pesos em tempo, custo, CO₂ e risco e mostra o efeito de cada viagem
          nas metas 11, 13 e 3 da Agenda 2030.
        </p>
        <div className="actions">
          <Link className="btn btn-hero-primario" to="/planejar">
            <Route size={18} aria-hidden="true" />
            Planejar uma viagem
          </Link>
          <Link className="btn quiet btn-hero-secundario" to="/ods">
            <BookOpen size={18} aria-hidden="true" />
            Entender os ODS
          </Link>
        </div>
      </section>

      <section>
        <h2>ODS no centro do produto</h2>
        <p className="section-lead">
          Cada funcionalidade está ligada a uma meta, com indicador e evidência no produto.
        </p>
        <div className="grid3">
          {odsPrincipais.map((item) => (
            <article key={item.codigo} className="card">
              <span className={`ods ods${item.codigo}`}>ODS {item.codigo}</span>
              <h3>{item.nome}</h3>
              <p>{item.resumo}</p>
              <Link className="btn quiet" to={`/ods#ods-${item.codigo}`}>
                <Target size={16} aria-hidden="true" />
                Abrir metas
              </Link>
            </article>
          ))}
        </div>
      </section>

      <section>
        <h2>Como funciona</h2>
        <ol className="steps">
          {PASSOS.map((passo) => (
            <li key={passo.n}>
              <span>{passo.n}</span>
              <div>
                <strong>{passo.titulo}</strong>
                <p>{passo.texto}</p>
              </div>
            </li>
          ))}
        </ol>
      </section>
    </div>
  )
}
