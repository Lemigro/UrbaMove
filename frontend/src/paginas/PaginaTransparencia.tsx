import { useCatalogo } from '../contexto/Catalogo'
import { ROTULO_MODAL, type Modal, type PreferenciaRota } from '../tipos'

const ORDEM_MODAIS: Modal[] = [
  'pe',
  'bicicleta',
  'coletivo',
  'brt',
  'metro',
  'aplicativo',
  'eletrico',
  'carro',
]

const ROTULO_PREFERENCIA: Record<PreferenciaRota, string> = {
  sustentavel: 'Mais sustentável',
  rapido: 'Mais rápido',
  barato: 'Econômica',
}

function formatarCusto(modal: Modal, fixo: number, porKm: number) {
  if (porKm > 0) {
    return `R$ ${fixo.toFixed(2)} + R$ ${porKm.toFixed(2)}/km`
  }
  if (fixo > 0) {
    return modal === 'coletivo' || modal === 'brt' || modal === 'metro'
      ? `tarifa R$ ${fixo.toFixed(2)}`
      : `R$ ${fixo.toFixed(2)}`
  }
  return 'R$ 0,00'
}

export function PaginaTransparencia() {
  const { fatores, corredor } = useCatalogo()
  const {
    co2GPorKm,
    kcalPorKm,
    custoBrl,
    fatorRede,
    velocidadeKmh,
    pesosPreferencia,
    fatorHorarioMotor,
    fatorHorarioTransito,
    fatorClimaAtivo,
    fatorClimaMotor,
  } = fatores

  const modais = ORDEM_MODAIS.filter((modal) => custoBrl?.[modal] != null)
  const preferencias = (Object.keys(pesosPreferencia ?? {}) as PreferenciaRota[]).filter(
    (chave) => pesosPreferencia?.[chave] != null,
  )
  const temContexto =
    fatorHorarioMotor != null &&
    fatorHorarioTransito != null &&
    fatorClimaAtivo != null &&
    fatorClimaMotor != null

  return (
    <div className="page narrow">
      <p className="kicker">Metodologia</p>
      <h1>Como o UrbaMove calcula cada viagem</h1>
      <p className="lede">
        Escopo acadêmico (APCA): corredor Alto da Sé (Olinda) → Igreja da Piedade. O
        caminho mínimo usa Dijkstra no grafo do trecho (A* entra na análise de expansão de nós).
        Tempo, custo, CO₂ e risco entram no ranking multiobjetivo.
      </p>

      {corredor ? (
        <>
          <h2>Grafo do corredor</h2>
          <p>
            {corredor.descricao} Atual: <strong>{corredor.nos}</strong> nós e{' '}
            <strong>{corredor.arestas}</strong> arestas. Algoritmo padrão:{' '}
            <code>{corredor.algoritmoPadrao}</code>. Complexidade típica com heap binário:{' '}
            O((V+E) log V).
          </p>
          <p>
            Origem padrão: {corredor.origemPadrao.nome}. Destino padrão:{' '}
            {corredor.destinoPadrao.nome}.
          </p>
        </>
      ) : null}

      <h2>Fórmula de CO₂</h2>
      <p>
        Emissão (g) = distância (km) × fator do modal (gCO₂e / km-passageiro). A distância do
        corredor vem do caminho encontrado no grafo (soma das arestas).
      </p>
      <div className="table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th>Modal</th>
              <th>gCO₂e / km</th>
              <th>kcal / km</th>
              <th>Custo</th>
              <th>Fator rede</th>
              <th>km/h base</th>
            </tr>
          </thead>
          <tbody>
            {modais.map((modal) => {
              const custo = custoBrl[modal]
              if (!custo) return null
              return (
                <tr key={modal}>
                  <td>{ROTULO_MODAL[modal]}</td>
                  <td>{co2GPorKm[modal] ?? '—'}</td>
                  <td>{kcalPorKm[modal] ?? '—'}</td>
                  <td>{formatarCusto(modal, custo.fixo, custo.porKm)}</td>
                  <td>{fatorRede[modal] ?? '—'}</td>
                  <td>{velocidadeKmh[modal] ?? '—'}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>

      {preferencias.length > 0 ? (
        <>
          <h2>Pesos multiobjetivo (preferência)</h2>
          <p>
            Score = w<sub>t</sub>·tempo<sub>norm</sub> + w<sub>c</sub>·custo<sub>norm</sub> +
            w<sub>e</sub>·CO₂<sub>norm</sub> + w<sub>r</sub>·risco<sub>norm</sub>. Menor score fica
            primeiro. Os pesos somam 1,0 em cada perfil.
          </p>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Preferência</th>
                  <th>Tempo</th>
                  <th>Custo</th>
                  <th>CO₂</th>
                  <th>Risco</th>
                </tr>
              </thead>
              <tbody>
                {preferencias.map((chave) => {
                  const pesos = pesosPreferencia![chave]!
                  return (
                    <tr key={chave}>
                      <td>{ROTULO_PREFERENCIA[chave] ?? chave}</td>
                      <td>{pesos.tempo.toFixed(2)}</td>
                      <td>{pesos.custo.toFixed(2)}</td>
                      <td>{pesos.co2.toFixed(2)}</td>
                      <td>{pesos.risco.toFixed(2)}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        </>
      ) : null}

      {temContexto ? (
        <>
          <h2>Variáveis de contexto</h2>
          <p>
            Tempo final (min) = tempo base × fator de horário × fator de clima. Os fatores abaixo
            vêm do catálogo da API.
          </p>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Horário</th>
                  <th>Motor / app / carro</th>
                  <th>Ônibus / BRT / metrô</th>
                </tr>
              </thead>
              <tbody>
                {(['manha', 'tarde', 'noite'] as const).map((h) => (
                  <tr key={h}>
                    <td>{h === 'manha' ? 'Manhã' : h === 'tarde' ? 'Tarde' : 'Noite'}</td>
                    <td>×{fatorHorarioMotor![h]}</td>
                    <td>×{fatorHorarioTransito![h]}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Clima</th>
                  <th>Ativo (a pé / bike)</th>
                  <th>Motor / coletivo</th>
                </tr>
              </thead>
              <tbody>
                {(['seco', 'chuva', 'calor'] as const).map((c) => (
                  <tr key={c}>
                    <td>{c === 'seco' ? 'Seco' : c === 'chuva' ? 'Chuva' : 'Calor'}</td>
                    <td>×{fatorClimaAtivo![c]}</td>
                    <td>×{fatorClimaMotor![c]}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p>
            Clima pode ser escolhido manualmente ou via <code>GET /api/clima</code> (Open-Meteo),
            que classifica seco / chuva / calor a partir de precipitação e temperatura na RMR.
          </p>
        </>
      ) : null}

      <h2>Bases utilizadas</h2>
      <ul>
        <li>Agenda 2030 — metas 11.2, 11.6, 13.3, 3.6, 9.1, 10.2 e 7.2.</li>
        <li>
          Fatores de emissão alinhados à literatura de transporte de passageiros (carro a
          gasolina na faixa de 170 g/km; ônibus com ocupação média na faixa de 89 g/km).
        </li>
        <li>
          Grafo acadêmico do corredor Alto da Sé (Olinda) → Igreja da Piedade: Dijkstra para o caminho; A* com
          heurística Haversine para comparar nós visitados (APCA).
        </li>
        <li>
          Mapa e camadas de ciclovia, metrô e ônibus da região. Fallback: Routes API ou estimativa
          simulada se o ponto não encaixar no grafo.
        </li>
        <li>
          Custo de cada trecho do grafo: distância do modal × (1 + 0,25 × ODS 9 + 0,25 × ODS 11).
          ODS 9 mede a falta de ciclovia ou de parada por perto; ODS 11, a emissão de CO₂ em relação
          ao carro. Nas opções Ônibus e Metrô, andar e embarcar são camadas do grafo ligadas por
          baldeações; no Metrô, a troca entre trem e ônibus só acontece nos Terminais Integrados.
        </li>
        <li>
          Risco viário: histórico de sinistros de trânsito em Recife, agregado por bairro. Trechos
          a pé ou de bicicleta com muitos registros envolvendo pedestre ou ciclista descem na
          lista. Olinda e Jaboatão entram com dados municipais de 2025 (RENAEST), sem separação por bairro.
        </li>
        <li>
          Carro elétrico: ~50 gCO₂e/km (rede elétrica BR, ordem de grandeza) e custo de energia
          (~R$ 0,15/km). Premissa: carga em casa/destino — não modela parada em eletroposto.
        </li>
        <li>
          Pesos multiobjetivo e fatores de horário/clima são parâmetros explícitos do catálogo
          (editáveis no backend). O clima em tempo real usa Open-Meteo; o tráfego em tempo real
          ainda não entra no modelo.
        </li>
      </ul>
    </div>
  )
}
