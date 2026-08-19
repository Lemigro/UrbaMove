import { usarCatalogo } from '../contexto/Catalogo'

export function PaginaTransparencia() {
  const { fatores } = usarCatalogo()
  const { co2GPorKm, kcalPorKm, custoBrl } = fatores

  return (
    <div className="page narrow">
      <p className="kicker">Metodologia</p>
      <h1>Como o UrbaMove calcula cada viagem</h1>
      <p className="lede">
        Indicadores de tempo, custo, CO₂ e calorias são gerados a partir do trajeto escolhido e
        dos fatores abaixo. As metas da Agenda 2030 orientam a comparação entre modos.
      </p>

      <h2>Fórmula de CO₂</h2>
      <p>
        Emissão (g) = distância (km) × fator do modal (gCO₂e / km-passageiro). A distância
        considera o traçado da via e um fator de rede, porque o percurso real não é uma linha
        reta.
      </p>
      <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>Modal</th>
            <th>gCO₂e / km</th>
            <th>kcal / km</th>
            <th>Custo</th>
          </tr>
        </thead>
        <tbody>
          <tr>
            <td>A pé</td>
            <td>{co2GPorKm.pe}</td>
            <td>{kcalPorKm.pe}</td>
            <td>R$ {custoBrl.pe.fixo.toFixed(2)}</td>
          </tr>
          <tr>
            <td>Bicicleta</td>
            <td>{co2GPorKm.bicicleta}</td>
            <td>{kcalPorKm.bicicleta}</td>
            <td>R$ {custoBrl.bicicleta.fixo.toFixed(2)}</td>
          </tr>
          <tr>
            <td>Coletivo</td>
            <td>{co2GPorKm.coletivo}</td>
            <td>{kcalPorKm.coletivo}</td>
            <td>tarifa R$ {custoBrl.coletivo.fixo.toFixed(2)}</td>
          </tr>
          <tr>
            <td>Carro</td>
            <td>{co2GPorKm.carro}</td>
            <td>{kcalPorKm.carro}</td>
            <td>
              R$ {custoBrl.carro.fixo.toFixed(2)} + R$ {custoBrl.carro.porKm.toFixed(2)}/km
            </td>
          </tr>
        </tbody>
      </table>
      </div>

      <h2>Bases utilizadas</h2>
      <ul>
        <li>Agenda 2030 — metas 11.2, 11.6, 13.3, 3.6, 9.1, 10.2 e 7.2.</li>
        <li>
          Fatores de emissão alinhados à literatura de transporte de passageiros (carro a
          gasolina na faixa de 170 g/km; ônibus com ocupação média na faixa de 89 g/km).
        </li>
        <li>
          Mapa e camadas de ciclovia, metrô e ônibus da região. Distância e traçado: Routes API,
          quando configurada; caso contrário, estimativa de percurso no servidor.
        </li>
        <li>
          Risco viário: histórico de sinistros de trânsito em Recife, agregado por bairro. Trechos
          a pé ou de bicicleta com muitos registros envolvendo pedestre ou ciclista descem na
          lista. Olinda e Jaboatão ainda não entram neste indicador.
        </li>
      </ul>
    </div>
  )
}
