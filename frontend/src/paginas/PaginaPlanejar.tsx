import { useEffect, useState } from 'react'
import { CloudSun, Eraser, MapPin, Route } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { CampoLugar } from '../componentes/CampoLugar'
import { CartaoRota } from '../componentes/CartaoRota'
import { MapaCidade } from '../componentes/MapaCidade'
import { useCatalogo } from '../contexto/Catalogo'
import { alertaErro, alertaSucesso, alertaAviso } from '../servicos/alertas'
import { identificarPonto, obterClimaAtual, obterRotas, registrarViagem } from '../servicos/api'
import { gravarViagemAtiva } from '../servicos/viagemAtiva'
import type { Clima, Coordenada, HorarioDia, Lugar, Modal, PreferenciaRota, RotaComparada } from '../tipos'

export function PaginaPlanejar() {
  const navegar = useNavigate()
  const { corredor } = useCatalogo()
  const [origem, definirOrigem] = useState<Lugar | null>(corredor?.origemPadrao ?? null)
  const [destino, definirDestino] = useState<Lugar | null>(corredor?.destinoPadrao ?? null)
  const [alvoClique, definirAlvoClique] = useState<'origem' | 'destino'>('origem')
  const [horario, definirHorario] = useState<HorarioDia>('manha')
  const [clima, definirClima] = useState<Clima>('seco')
  const [preferencia, definirPreferencia] = useState<PreferenciaRota>('sustentavel')
  const [modalAtivo, definirModalAtivo] = useState<Modal | null>(null)
  const [rotas, definirRotas] = useState<RotaComparada[]>([])
  const [carregandoClima, definirCarregandoClima] = useState(false)
  const [calculando, definirCalculando] = useState(false)

  // Garante Sé → Piedade ao abrir Planejar (e se o catálogo chegar depois).
  useEffect(() => {
    if (!corredor) return
    definirOrigem((atual) => atual ?? corredor.origemPadrao)
    definirDestino((atual) => atual ?? corredor.destinoPadrao)
  }, [corredor])

  const trechoInvalido = Boolean(
    origem && destino && origem.lat === destino.lat && origem.lng === destino.lng,
  )

  useEffect(() => {
    if (trechoInvalido) {
      void alertaAviso('Trecho inválido', 'Escolha origem e destino diferentes.')
    }
  }, [trechoInvalido])

  async function calcularRotas() {
    if (!origem || !destino || trechoInvalido) return
    definirCalculando(true)
    try {
      const resposta = await obterRotas(origem, destino, { horario, clima, preferencia })
      definirRotas(resposta.rotas)
    } catch (falha) {
      definirRotas([])
      void alertaErro(
        'Não foi possível comparar as rotas',
        falha instanceof Error ? falha.message : 'Tente de novo em instantes.',
      )
    } finally {
      definirCalculando(false)
    }
  }

  async function marcarNoMapa(coordenada: Coordenada) {
    try {
      const { lugar } = await identificarPonto(coordenada[0], coordenada[1])
      if (alvoClique === 'origem') {
        definirOrigem(lugar)
        if (!destino) definirAlvoClique('destino')
      } else {
        definirDestino(lugar)
      }
    } catch (falha) {
      void alertaErro(
        'Não foi possível ler o ponto',
        falha instanceof Error ? falha.message : 'Tente outro local no mapa.',
      )
    }
  }

  async function salvarRota(rota: RotaComparada) {
    if (!origem || !destino) return
    try {
      await registrarViagem(origem, destino, rota.modal)
      void alertaSucesso('Viagem salva', `${rota.rotulo} entrou no painel da semana.`)
    } catch (falha) {
      void alertaErro(
        'Não foi possível salvar',
        falha instanceof Error ? falha.message : 'Tente de novo em instantes.',
      )
    }
  }

  function comecarViagem(rota: RotaComparada) {
    if (!origem || !destino) return
    const viagem = { origem, destino, rota }
    gravarViagemAtiva(viagem)
    definirModalAtivo(rota.modal)
    navegar('/navegar', { state: { viagem } })
  }

  async function aplicarClimaAtual() {
    definirCarregandoClima(true)
    try {
      const ponto = origem ?? destino
      const resposta = await obterClimaAtual(ponto?.lat, ponto?.lng)
      definirClima(resposta.clima)
      void alertaSucesso(
        'Clima atualizado',
        `${resposta.descricao} · ${resposta.temperaturaC.toFixed(0)} °C → ${resposta.clima}`,
      )
    } catch (falha) {
      void alertaErro(
        'Não foi possível ler o clima',
        falha instanceof Error ? falha.message : 'Tente de novo em instantes.',
      )
    } finally {
      definirCarregandoClima(false)
    }
  }

  function aplicarTrechoAcademico() {
    if (!corredor) return
    definirOrigem(corredor.origemPadrao)
    definirDestino(corredor.destinoPadrao)
    definirModalAtivo(null)
    definirAlvoClique('destino')
  }

  return (
    <div className="page split">
      <section>
        <p className="kicker">Planejar viagem · APCA</p>
        <h1>Compare os modos no corredor Alto da Sé (Olinda) → Piedade</h1>
        <p className="lede">
          Escopo acadêmico: Alto da Sé (Olinda) até a Igreja da Piedade. O trajeto sai de
          Dijkstra (e A* para métrica de expansão) sobre o grafo do corredor. Horário, clima e
          preferência ajustam o ranking multiobjetivo.
        </p>
        <form className="plan-form" onSubmit={(evento) => evento.preventDefault()}>
          <CampoLugar
            rotulo="Origem"
            valor={origem}
            ativo={alvoClique === 'origem'}
            aoFocar={() => definirAlvoClique('origem')}
            aoEscolher={definirOrigem}
          />
          <CampoLugar
            rotulo="Destino"
            valor={destino}
            ativo={alvoClique === 'destino'}
            aoFocar={() => definirAlvoClique('destino')}
            aoEscolher={definirDestino}
          />
          {corredor ? (
            <button type="button" className="btn quiet" onClick={aplicarTrechoAcademico}>
              <Route size={16} aria-hidden="true" />
              Usar Alto da Sé (Olinda) → Igreja da Piedade
            </button>
          ) : null}
          <div className="plan-vars">
            <label>
              Horário
              <select
                value={horario}
                onChange={(evento) => definirHorario(evento.target.value as HorarioDia)}
              >
                <option value="manha">Manhã</option>
                <option value="tarde">Tarde</option>
                <option value="noite">Noite</option>
              </select>
            </label>
            <label>
              Clima
              <select
                value={clima}
                onChange={(evento) => definirClima(evento.target.value as Clima)}
              >
                <option value="seco">Seco</option>
                <option value="chuva">Chuva</option>
                <option value="calor">Calor</option>
              </select>
            </label>
            <label>
              Preferência
              <select
                value={preferencia}
                onChange={(evento) => definirPreferencia(evento.target.value as PreferenciaRota)}
              >
                <option value="sustentavel">Mais sustentável</option>
                <option value="rapido">Mais rápido</option>
                <option value="barato">Econômica</option>
              </select>
            </label>
          </div>
          <button
            type="button"
            className="btn"
            disabled={!origem || !destino || trechoInvalido || calculando}
            onClick={() => void calcularRotas()}
          >
            <Route size={16} aria-hidden="true" />
            {calculando ? 'Calculando…' : 'Calcular rota'}
          </button>
          <button
            type="button"
            className="btn quiet"
            disabled={carregandoClima}
            onClick={() => void aplicarClimaAtual()}
          >
            <CloudSun size={16} aria-hidden="true" />
            {carregandoClima ? 'Lendo clima…' : 'Usar clima atual'}
          </button>
          <button
            type="button"
            className="btn quiet"
            disabled={!origem && !destino}
            onClick={() => {
              definirOrigem(null)
              definirDestino(null)
              definirRotas([])
              definirModalAtivo(null)
              definirAlvoClique('origem')
            }}
          >
            <Eraser size={16} aria-hidden="true" />
            Limpar origem e destino
          </button>
          <p className="map-hint">
            <MapPin size={16} aria-hidden="true" />
            Clique no mapa (dentro do corredor) para marcar a {alvoClique}.
            {corredor ? ` Grafo: ${corredor.nos} nós · ${corredor.arestas} arestas.` : null}
          </p>
        </form>
        <div className="cards">
          {rotas.map((rota) => (
            <CartaoRota
              key={rota.modal}
              rota={rota}
              selecionado={modalAtivo === rota.modal}
              aoSelecionar={() => definirModalAtivo(rota.modal)}
              aoSalvar={() => void salvarRota(rota)}
              aoComecar={() => comecarViagem(rota)}
            />
          ))}
        </div>
      </section>
      <aside className="atlas" aria-label="Mapa da rota">
        <MapaCidade
          origem={origem ? [origem.lat, origem.lng] : undefined}
          destino={destino ? [destino.lat, destino.lng] : undefined}
          nomeOrigem={origem?.nome}
          nomeDestino={destino?.nome}
          rotas={rotas.map((rota) => ({ modal: rota.modal, trajeto: rota.trajeto }))}
          modalAtivo={modalAtivo}
          aoClicar={(coordenada) => void marcarNoMapa(coordenada)}
        />
        <p className="map-cap">
          {rotas.some((rota) => rota.fonte === 'dijkstra')
            ? 'Traçado pelo grafo do corredor (Dijkstra). As notas comparam expansão com A*.'
            : rotas.some((rota) => rota.fonte === 'google')
              ? 'Traçado e tempo calculados pela Routes API. O CO₂ segue os fatores do UrbaMove.'
              : 'Use o atalho Alto da Sé (Olinda) → Piedade ou clique no corredor da orla.'}
        </p>
      </aside>
    </div>
  )
}
