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
import br.urbamove.model.PesosCriterio;

@Service
public class CatalogoService {

  public static final Cidade CIDADE = new Cidade(
      "Corredor Alto da Sé (Olinda) → Igreja da Piedade",
      new double[] {-8.120, -34.895},
      12,
      new double[] {-8.0728, -34.8954},
      List.of("Recife", "Jaboatão dos Guararapes")
  );

  private static final Map<String, Double> CO2_G_POR_KM = mapa(
      0.0, 0.0, 89.0, 70.0, 45.0, 171.0, 50.0, 171.0
  );
  private static final Map<String, Double> KCAL_POR_KM = mapa(
      55.0, 32.0, 8.0, 6.0, 5.0, 0.0, 0.0, 0.0
  );
  private static final Map<String, Double> VELOCIDADE_KMH = mapa(
      4.6, 14.0, 16.0, 22.0, 28.0, 20.0, 22.0, 22.0
  );
  private static final Map<String, Double> FATOR_REDE = mapa(
      1.28, 1.18, 1.40, 1.30, 1.22, 1.24, 1.22, 1.22
  );
  private static final Map<String, CustoModal> CUSTO_BRL;
  static {
    Map<String, CustoModal> custos = new LinkedHashMap<>();
    custos.put("pe", new CustoModal(0, 0));
    custos.put("bicicleta", new CustoModal(0, 0));
    custos.put("coletivo", new CustoModal(4.50, 0));
    custos.put("brt", new CustoModal(4.50, 0));
    custos.put("metro", new CustoModal(4.50, 0));
    custos.put("aplicativo", new CustoModal(7.5, 1.6));
    // ~0,16 kWh/km × ~R$ 0,95/kWh (tarifa residencial aproximada RMR)
    custos.put("eletrico", new CustoModal(0, 0.15));
    custos.put("carro", new CustoModal(8, 0.85));
    CUSTO_BRL = Map.copyOf(custos);
  }

  private static final Map<String, PesosCriterio> PESOS_PREFERENCIA;
  static {
    Map<String, PesosCriterio> pesos = new LinkedHashMap<>();
    // Preferência sustentável: prioriza CO2 e risco
    pesos.put("sustentavel", new PesosCriterio(0.15, 0.15, 0.45, 0.25));
    // Preferência rápido: prioriza tempo
    pesos.put("rapido", new PesosCriterio(0.55, 0.15, 0.15, 0.15));
    // Preferência barato: prioriza custo
    pesos.put("barato", new PesosCriterio(0.15, 0.55, 0.15, 0.15));
    PESOS_PREFERENCIA = Map.copyOf(pesos);
  }

  /** Multiplicadores de tempo por horário (motor = carro/app). */
  private static final Map<String, Double> FATOR_HORARIO_MOTOR = Map.of(
      "manha", 1.15,
      "tarde", 1.45,
      "noite", 1.10
  );
  /** Multiplicadores de tempo por horário (ônibus/BRT; metrô usa valor mais brando). */
  private static final Map<String, Double> FATOR_HORARIO_TRANSITO = Map.of(
      "manha", 1.10,
      "tarde", 1.25,
      "noite", 1.35
  );
  private static final Map<String, Double> FATOR_CLIMA_ATIVO = Map.of(
      "seco", 1.0,
      "chuva", 1.45,
      "calor", 1.28
  );
  private static final Map<String, Double> FATOR_CLIMA_MOTOR = Map.of(
      "seco", 1.0,
      "chuva", 1.15,
      "calor", 1.05
  );

  private final UrbamoveProperties propriedades;
  private final CamadasOsmService camadasOsm;
  private final CorredorService corredor;

  public CatalogoService(
      UrbamoveProperties propriedades,
      CamadasOsmService camadasOsm,
      CorredorService corredor
  ) {
    this.propriedades = propriedades;
    this.camadasOsm = camadasOsm;
    this.corredor = corredor;
  }

  public Catalogo obter() {
    return new Catalogo(
        CIDADE,
        paginasOds(),
        camadasOsm.listar(),
        fatores(),
        propriedades.googleHabilitado(),
        corredor.descricao()
    );
  }

  public Fatores fatores() {
    return new Fatores(
        CO2_G_POR_KM,
        KCAL_POR_KM,
        VELOCIDADE_KMH,
        CUSTO_BRL,
        FATOR_REDE,
        PESOS_PREFERENCIA,
        FATOR_HORARIO_MOTOR,
        FATOR_HORARIO_TRANSITO,
        FATOR_CLIMA_ATIVO,
        FATOR_CLIMA_MOTOR
    );
  }

  public PesosCriterio pesosDaPreferencia(String preferencia) {
    return PESOS_PREFERENCIA.getOrDefault(
        preferencia == null ? "sustentavel" : preferencia,
        PESOS_PREFERENCIA.get("sustentavel")
    );
  }

  /** Emissão do modal em relação ao carro a combustão (0 a 1). */
  public static double co2Relativo(br.urbamove.model.Modal modal) {
    return CO2_G_POR_KM.get(modal.getCodigo()) / CO2_G_POR_KM.get("carro");
  }

  public static double velocidadePadraoKmh(br.urbamove.model.Modal modal) {
    return VELOCIDADE_KMH.get(modal.getCodigo());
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

  private static Map<String, Double> mapa(
      double pe,
      double bicicleta,
      double coletivo,
      double brt,
      double metro,
      double aplicativo,
      double eletrico,
      double carro
  ) {
    Map<String, Double> valores = new LinkedHashMap<>();
    valores.put("pe", pe);
    valores.put("bicicleta", bicicleta);
    valores.put("coletivo", coletivo);
    valores.put("brt", brt);
    valores.put("metro", metro);
    valores.put("aplicativo", aplicativo);
    valores.put("eletrico", eletrico);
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
