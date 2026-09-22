import { useEffect, useMemo, useState } from 'react'
import { BookmarkPlus, Flag, LocateFixed, NavigationOff, X } from 'lucide-react'
import { useLocation, useNavigate } from 'react-router-dom'
import { MapaCidade } from '../componentes/MapaCidade'
import { alertaErro, alertaSucesso } from '../servicos/alertas'
import { registrarViagem } from '../servicos/api'
import {
  gravarViagemAtiva,
  limparViagemAtiva,
  lerViagemAtiva,
  type ViagemAtiva,
} from '../servicos/viagemAtiva'
import { ROTULO_MODAL, type Coordenada, type Modal } from '../tipos'
import {
  distanciaMetros,
  formatarDistancia,
  indiceMaisProximo,
} from '../utilitarios/geo'
import { formatarMinutos } from '../utilitarios/formatacao'

const RAIO_CHEGADA_M = 90

function dicaModal(modal: Modal): string {
  switch (modal) {
    case 'pe':
      return 'Siga o traçado a pé. O GPS atualiza sua posição no mapa.'
    case 'bicicleta':
      return 'Siga o traçado de bicicleta. Prefira ciclovias quando o mapa indicar.'
    case 'coletivo':
    case 'brt':
      return 'Vá até o ponto/eixo do coletivo e complete o trecho no ônibus ou BRT.'
    case 'metro':
      return 'Dirija-se à estação mais próxima e siga de metrô/VLT até o destino.'
    case 'aplicativo':
    case 'carro':
    case 'eletrico':
      return 'Siga o traçado no mapa. Use com atenção no trânsito da orla.'
    default:
      return 'Siga o traçado da rota escolhida.'
  }
}

export function PaginaNavegar() {
  const navegar = useNavigate()
  const local = useLocation()
  const [viagem] = useState<ViagemAtiva | null>(() => {
    const doEstado = (local.state as { viagem?: ViagemAtiva } | null)?.viagem
    return doEstado ?? lerViagemAtiva()
  })
  const [posicao, definirPosicao] = useState<Coordenada | null>(null)
  const [erroGps, definirErroGps] = useState<string | null>(null)
  const [chegou, definirChegou] = useState(false)
  const [seguir, definirSeguir] = useState(true)
  const [salvando, definirSalvando] = useState(false)

  useEffect(() => {
    if (viagem) gravarViagemAtiva(viagem)
  }, [viagem])

  useEffect(() => {
    if (!viagem) return
    if (!navigator.geolocation) {
      definirErroGps('Geolocalização não disponível neste navegador.')
      return
    }
    const id = navigator.geolocation.watchPosition(
      (leitura) => {
        definirPosicao([leitura.coords.latitude, leitura.coords.longitude])
        definirErroGps(null)
      },
      (falha) => {
        definirErroGps(
          falha.code === falha.PERMISSION_DENIED
            ? 'Permita o acesso à localização para guiar a viagem.'
            : 'Não foi possível obter o GPS. Verifique o sinal e tente de novo.',
        )
      },
      { enableHighAccuracy: true, maximumAge: 4_000, timeout: 15_000 },
    )
    return () => navigator.geolocation.clearWatch(id)
  }, [viagem])

  const destinoCoord: Coordenada | null = viagem
    ? [viagem.destino.lat, viagem.destino.lng]
    : null

  const metrosRestantes = useMemo(() => {
    if (!posicao || !destinoCoord) return null
    return distanciaMetros(posicao, destinoCoord)
  }, [posicao, destinoCoord])

  const progresso = useMemo(() => {
    if (!viagem || !posicao || viagem.rota.trajeto.length < 2) return 0
    const indice = indiceMaisProximo(viagem.rota.trajeto, posicao)
    return Math.min(100, Math.round((indice / (viagem.rota.trajeto.length - 1)) * 100))
  }, [viagem, posicao])

  useEffect(() => {
    if (chegou || metrosRestantes == null) return
    if (metrosRestantes <= RAIO_CHEGADA_M) {
      definirChegou(true)
      definirSeguir(false)
      void alertaSucesso('Você chegou', 'Quer salvar esta viagem no painel da semana?')
    }
  }, [metrosRestantes, chegou])

  function encerrar() {
    limparViagemAtiva()
    navegar('/planejar', { replace: true })
  }

  async function salvarNaSemana() {
    if (!viagem) return
    definirSalvando(true)
    try {
      await registrarViagem(viagem.origem, viagem.destino, viagem.rota.modal)
      limparViagemAtiva()
      void alertaSucesso('Viagem salva', `${viagem.rota.rotulo} entrou no painel da semana.`)
      navegar('/impacto', { replace: true })
    } catch (falha) {
      void alertaErro(
        'Não foi possível salvar',
        falha instanceof Error ? falha.message : 'Tente de novo em instantes.',
      )
    } finally {
      definirSalvando(false)
    }
  }

  if (!viagem) {
    return (
      <div className="page narrow">
        <p className="kicker">Navegação</p>
        <h1>Nenhuma viagem em andamento</h1>
        <p className="lede">Escolha uma sugestão em Planejar e toque em Começar viagem.</p>
        <button type="button" className="btn" onClick={() => navegar('/planejar')}>
          Ir para Planejar
        </button>
      </div>
    )
  }

  const { origem, destino, rota } = viagem

  return (
    <div className="page split navegar">
      <section className="navegar-painel">
        <p className="kicker">Em viagem · {ROTULO_MODAL[rota.modal]}</p>
        <h1>
          {origem.nome} → {destino.nome}
        </h1>
        <p className="lede">{dicaModal(rota.modal)}</p>

        <div className="navegar-status card">
          {erroGps ? (
            <p className="alerta-risco">
              <LocateFixed size={16} aria-hidden="true" />
              {erroGps}
            </p>
          ) : posicao == null ? (
            <p className="fonte-rota">
              <LocateFixed size={16} aria-hidden="true" />
              Buscando GPS…
            </p>
          ) : chegou ? (
            <p className="ok navegar-chegou">
              <Flag size={16} aria-hidden="true" />
              Destino alcançado
            </p>
          ) : (
            <p className="fonte-rota">
              <LocateFixed size={16} aria-hidden="true" />
              GPS ativo · precisão em tempo real
            </p>
          )}

          <dl className="metrics">
            <div>
              <dt>Restam</dt>
              <dd>
                {metrosRestantes == null ? '—' : formatarDistancia(metrosRestantes)}
              </dd>
            </div>
            <div>
              <dt>Estimativa</dt>
              <dd>{formatarMinutos(rota.minutos)}</dd>
            </div>
            <div>
              <dt>Trajeto</dt>
              <dd>{rota.km.toString().replace('.', ',')} km</dd>
            </div>
            <div>
              <dt>Progresso</dt>
              <dd>{progresso}%</dd>
            </div>
          </dl>
          <div className="bar" aria-label="Progresso no trajeto">
            <span style={{ width: `${progresso}%` }} />
          </div>
        </div>

        <div className="navegar-acoes">
          <label className="navegar-seguir">
            <input
              type="checkbox"
              checked={seguir}
              onChange={(evento) => definirSeguir(evento.target.checked)}
            />
            Seguir GPS no mapa
          </label>
          {chegou || posicao ? (
            <button
              type="button"
              className="btn"
              disabled={salvando}
              onClick={() => void salvarNaSemana()}
            >
              <BookmarkPlus size={16} aria-hidden="true" />
              {salvando ? 'Salvando…' : 'Salvar na semana'}
            </button>
          ) : null}
          <button type="button" className="ghost" onClick={encerrar}>
            {chegou ? (
              <>
                <X size={16} aria-hidden="true" />
                Encerrar sem salvar
              </>
            ) : (
              <>
                <NavigationOff size={16} aria-hidden="true" />
                Encerrar viagem
              </>
            )}
          </button>
        </div>
      </section>

      <aside className="atlas" aria-label="Mapa da navegação">
        <MapaCidade
          origem={[origem.lat, origem.lng]}
          destino={[destino.lat, destino.lng]}
          nomeOrigem={origem.nome}
          nomeDestino={destino.nome}
          rotas={[{ modal: rota.modal, trajeto: rota.trajeto }]}
          modalAtivo={rota.modal}
          posicaoUsuario={posicao}
          seguirUsuario={seguir && Boolean(posicao)}
        />
        <p className="map-cap">
          Pino laranja: sua posição. Traçado: rota {rota.rotulo.toLowerCase()}.
        </p>
      </aside>
    </div>
  )
}
