import { BookmarkPlus, Cloud, Flame, Navigation, Ruler, ShieldAlert, Timer, Wallet } from 'lucide-react'
import { DistintivoOds } from './DistintivoOds'
import { formatarBrl, formatarKg, formatarMinutos } from '../utilitarios/formatacao'
import type { RotaComparada } from '../tipos'

type PropriedadesCartao = {
  rota: RotaComparada
  selecionado: boolean
  aoSelecionar: () => void
  aoSalvar: () => void
  aoComecar: () => void
}

function rotuloFonte(fonte: RotaComparada['fonte']): string | null {
  if (fonte === 'google') return 'Traçado: Google Routes'
  if (fonte === 'dijkstra') return 'Traçado: grafo do corredor'
  if (fonte === 'simulacao') return 'Traçado: estimativa'
  return null
}

export function CartaoRota({
  rota,
  selecionado,
  aoSelecionar,
  aoSalvar,
  aoComecar,
}: PropriedadesCartao) {
  const fonte = rotuloFonte(rota.fonte)
  const notas = rota.notas.slice(0, 4)

  return (
    <article className={selecionado ? 'card route selected' : 'card route'}>
      <button type="button" className="card-hit" onClick={aoSelecionar} aria-pressed={selecionado}>
        <header className="card-top">
          <h3>{rota.rotulo}</h3>
          <strong className="metric-inline">
            <Timer size={16} aria-hidden="true" />
            {formatarMinutos(rota.minutos)}
          </strong>
        </header>
        {rota.pontuacao != null ? (
          <p className="fonte-rota">
            Pontuação {rota.pontuacao.toFixed(3).replace('.', ',')} — quanto menor, melhor nesta
            preferência
          </p>
        ) : null}
        {fonte ? <p className="fonte-rota">{fonte}</p> : null}
        {rota.riscoViario?.inviavel ? (
          <p className="alerta-risco">
            <ShieldAlert size={16} aria-hidden="true" />
            Pouco recomendável neste trecho (histórico de acidentes)
          </p>
        ) : rota.riscoViario?.nivel === 'alto' ? (
          <p className="alerta-risco suave">
            <ShieldAlert size={16} aria-hidden="true" />
            Corredor com muitos acidentes no histórico
          </p>
        ) : null}
        <dl className="metrics">
          <div>
            <dt>
              <Cloud size={14} aria-hidden="true" /> CO₂
            </dt>
            <dd>{formatarKg(rota.co2g / 1000)}</dd>
          </div>
          <div>
            <dt>
              <Wallet size={14} aria-hidden="true" /> Custo
            </dt>
            <dd>{formatarBrl(rota.custoBrl)}</dd>
          </div>
          <div>
            <dt>
              <Ruler size={14} aria-hidden="true" /> Distância
            </dt>
            <dd>{rota.km.toString().replace('.', ',')} km</dd>
          </div>
          <div>
            <dt>
              <Flame size={14} aria-hidden="true" /> Calorias
            </dt>
            <dd>{rota.calorias} kcal</dd>
          </div>
        </dl>
        <div className="stamps">
          {rota.selos.map((selo) => (
            <DistintivoOds key={`${rota.modal}-${selo.codigo}-${selo.meta}`} selo={selo} />
          ))}
          {rota.acessivel ? <span className="ods ods10">rota acessível</span> : null}
        </div>
      </button>
      {notas.length > 0 ? (
        <ul className="notes">
          {notas.map((nota) => (
            <li key={nota}>{nota}</li>
          ))}
        </ul>
      ) : null}
      <div className="route-acoes">
        <button type="button" className="btn" onClick={aoComecar}>
          <Navigation size={16} aria-hidden="true" />
          Começar viagem
        </button>
        <button type="button" className="ghost" onClick={aoSalvar}>
          <BookmarkPlus size={16} aria-hidden="true" />
          Salvar na semana
        </button>
      </div>
    </article>
  )
}
