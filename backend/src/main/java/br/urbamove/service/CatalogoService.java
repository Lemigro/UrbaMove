package br.urbamove.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.model.Catalogo;
import br.urbamove.model.Cidade;
import br.urbamove.model.ConteudoOds;
import br.urbamove.model.CustoModal;
import br.urbamove.model.Fatores;
import br.urbamove.model.MetaOds;

@Service
public class CatalogoService {

  public static final Cidade CIDADE = new Cidade(
      "Recife, Olinda e Jaboatão dos Guararapes",
      new double[] {-8.06, -34.92},
      11,
      new double[] {-8.0728, -34.8954},
      TerritorioRmr.MUNICIPIOS
  );

  private static final Map<String, Double> CO2_G_POR_KM = mapa(
      0.0, 0.0, 89.0, 171.0
  );
  private static final Map<String, Double> KCAL_POR_KM = mapa(
      55.0, 32.0, 8.0, 0.0
  );
  private static final Map<String, Double> VELOCIDADE_KMH = mapa(
      4.6, 14.0, 18.0, 22.0
  );
  private static final Map<String, Double> FATOR_REDE = mapa(
      1.28, 1.18, 1.36, 1.22
  );
  private static final Map<String, CustoModal> CUSTO_BRL = Map.of(
      "pe", new CustoModal(0, 0),
      "bicicleta", new CustoModal(0, 0),
      "coletivo", new CustoModal(5, 0),
      "carro", new CustoModal(8, 0.85)
  );

  private final UrbamoveProperties propriedades;
  private final CamadasOsmService camadasOsm;

  public CatalogoService(UrbamoveProperties propriedades, CamadasOsmService camadasOsm) {
    this.propriedades = propriedades;
    this.camadasOsm = camadasOsm;
  }

  public Catalogo obter() {
    return new Catalogo(CIDADE, paginasOds(), camadasOsm.listar(), fatores(), propriedades.googleHabilitado());
  }

  public Fatores fatores() {
    return new Fatores(CO2_G_POR_KM, KCAL_POR_KM, VELOCIDADE_KMH, CUSTO_BRL, FATOR_REDE);
  }

  public double co2PorKm(String modal) {
    return CO2_G_POR_KM.getOrDefault(modal, 0.0);
  }

  public double kcalPorKm(String modal) {
    return KCAL_POR_KM.getOrDefault(modal, 0.0);
  }

  public double velocidadeKmh(String modal) {
    return VELOCIDADE_KMH.getOrDefault(modal, 1.0);
  }

  public double fatorRede(String modal) {
    return FATOR_REDE.getOrDefault(modal, 1.0);
  }

  public CustoModal custo(String modal) {
    return CUSTO_BRL.getOrDefault(modal, new CustoModal(0, 0));
  }

  private static Map<String, Double> mapa(double pe, double bicicleta, double coletivo, double carro) {
    Map<String, Double> valores = new LinkedHashMap<>();
    valores.put("pe", pe);
    valores.put("bicicleta", bicicleta);
    valores.put("coletivo", coletivo);
    valores.put("carro", carro);
    return Map.copyOf(valores);
  }

  private static List<ConteudoOds> paginasOds() {
    return List.of(
        new ConteudoOds(
            "11",
            "Cidades e comunidades sustentáveis",
            "#fd9d24",
            "principal",
            "Tornar cidades inclusivas, seguras, resilientes e sustentáveis. No deslocamento do dia a dia, a meta 11.2 pede transporte acessível; a 11.6 pede menos impacto ambiental urbano.",
            List.of(
                new MetaOds(
                    "11.2",
                    "Acesso a transporte seguro, acessível e sustentável",
                    "O UrbaMove prioriza a pé, bicicleta e coletivo e mostra o custo e o tempo de cada opção, não só a do carro."
                ),
                new MetaOds(
                    "11.6",
                    "Reduzir o impacto ambiental das cidades",
                    "Cada rota exibe CO₂ estimado. O painel soma o que você evitou em relação ao carro na mesma semana."
                )
            )
        ),
        new ConteudoOds(
            "13",
            "Ação contra a mudança global do clima",
            "#3f7e44",
            "principal",
            "Tomar medidas urgentes contra a crise climática. A meta 13.3 pede educação e consciência — o app traduz grama de CO₂ em escolha concreta de modal.",
            List.of(
                new MetaOds(
                    "13.3",
                    "Educação e capacidade de mitigação",
                    "Comparativo lado a lado, meta semanal de CO₂ evitado e página de transparência com as fórmulas."
                )
            )
        ),
        new ConteudoOds(
            "3",
            "Saúde e bem-estar",
            "#4c9f38",
            "principal",
            "Assegurar vida saudável. No trânsito urbano isso passa por menos mortes (3.6) e por deslocamento ativo, que também reduz exposição prolongada ao escapamento do carro.",
            List.of(
                new MetaOds(
                    "3.6",
                    "Reduzir mortes e feridos no trânsito",
                    "A pé e de bicicleta só ficam no topo se o trecho não tiver alto risco viário em Recife."
                ),
                new MetaOds(
                    "3.saude",
                    "Atividade física no deslocamento",
                    "Calorias estimadas a pé e de bicicleta entram no card da rota, junto do CO₂."
                )
            )
        ),
        new ConteudoOds(
            "9",
            "Indústria, inovação e infraestrutura",
            "#f36d25",
            "apoio",
            "A meta 9.1 pede infraestrutura de qualidade e acessível. O mapa apresenta ciclovias e estações em Recife, Olinda e Jaboatão dos Guararapes.",
            List.of(
                new MetaOds(
                    "9.1",
                    "Infraestrutura sustentável e acessível",
                    "Explore Recife, Olinda e Jaboatão com ciclovias, metrô e pontos de ônibus."
                )
            )
        ),
        new ConteudoOds(
            "10",
            "Redução das desigualdades",
            "#dd1367",
            "apoio",
            "A meta 10.2 fala em inclusão. A rota marcada como acessível privilegia o metrô com menos transferências quando origem e destino têm estação.",
            List.of(
                new MetaOds(
                    "10.2",
                    "Inclusão social, econômica e política",
                    "Selo de acessibilidade no coletivo quando há estação nos dois pontos."
                )
            )
        ),
        new ConteudoOds(
            "7",
            "Energia limpa e acessível",
            "#fcc30b",
            "apoio",
            "A meta 7.2 pede mais energia renovável. O metrô e o VLT da Região Metropolitana são elétricos; o app destaca isso quando o trecho coletivo entra na rota.",
            List.of(
                new MetaOds(
                    "7.2",
                    "Aumentar a participação de renováveis",
                    "Nota no modal coletivo: parte do trecho pode ser sobre trilhos elétricos."
                )
            )
        )
    );
  }
}
