import { useEffect } from 'react'
import { usarCatalogo } from '../contexto/Catalogo'

export function PaginaOds() {
  const { ods } = usarCatalogo()

  useEffect(() => {
    const id = window.location.hash.replace('#', '')
    if (id) document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }, [])

  return (
    <div className="page">
      <p className="kicker">Agenda 2030</p>
      <h1>Metas que o UrbaMove acompanha</h1>
      <p className="lede">
        Prioritárias: 11, 13 e 3. Complementares: 7, 9 e 10. Cada meta descreve como o produto
        traduz o indicador em decisão de deslocamento.
      </p>
      <div className="ods-stack">
        {ods.map((item) => (
          <article key={item.codigo} id={`ods-${item.codigo}`} className="card ods-block">
            <header>
              <span className={`ods ods${item.codigo}`}>ODS {item.codigo}</span>
              <span className="role">{item.papel === 'principal' ? 'prioritária' : 'complementar'}</span>
            </header>
            <h2>{item.nome}</h2>
            <p>{item.resumo}</p>
            <ul>
              {item.metas.map((meta) => (
                <li key={meta.id}>
                  <strong>{meta.id} — {meta.titulo}</strong>
                  <span>{meta.como}</span>
                </li>
              ))}
            </ul>
          </article>
        ))}
      </div>
    </div>
  )
}
