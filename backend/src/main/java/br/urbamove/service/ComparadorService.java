package br.urbamove.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.model.CustoModal;
import br.urbamove.model.Lugar;
import br.urbamove.model.Modal;
import br.urbamove.model.PesosCriterio;
import br.urbamove.model.RiscoViario;
import br.urbamove.model.RotaComparada;
import br.urbamove.model.SeloOds;
import br.urbamove.model.TrechoGoogle;

@Service
public class ComparadorService {

  private final CatalogoService catalogo;
  private final GoogleRotasService googleRotas;
  private final UrbamoveProperties propriedades;
  private final RiscoViarioService riscoViario;
  private final CorredorService corredor;

  public ComparadorService(
      CatalogoService catalogo,
      GoogleRotasService googleRotas,
      UrbamoveProperties propriedades,
      RiscoViarioService riscoViario,
      CorredorService corredor
  ) {
    this.catalogo = catalogo;
    this.googleRotas = googleRotas;
    this.propriedades = propriedades;
    this.riscoViario = riscoViario;
    this.corredor = corredor;
  }

  public List<RotaComparada> comparar(Lugar origem, Lugar destino, String horario, String clima) {
    Contexto contexto = new Contexto(horario, clima);
    List<RotaComparada> rotas = new ArrayList<>();
    for (Modal modal : Modal.values()) {
      rotas.add(rotaDoModal(modal, origem, destino, contexto));
    }
    return rotas;
  }

  /**
   * Ordenação multiobjetivo: score = Σ (peso_i × critério_i normalizado).
   * Menor score = melhor. Os pesos vêm da preferência do usuário.
   */
  public List<RotaComparada> ordenar(List<RotaComparada> rotas, String preferencia, String clima) {
    if (rotas == null || rotas.isEmpty()) {
      return List.of();
    }
    PesosCriterio pesos = catalogo.pesosDaPreferencia(preferencia);
    double maxMin = Math.max(1, rotas.stream().mapToInt(RotaComparada::minutos).max().orElse(1));
    double maxCusto = Math.max(0.01, rotas.stream().mapToDouble(RotaComparada::custoBrl).max().orElse(0.01));
    double maxCo2 = Math.max(1, rotas.stream().mapToInt(RotaComparada::co2g).max().orElse(1));

    return rotas.stream()
        .map(rota -> comPontuacao(rota, pesos, maxMin, maxCusto, maxCo2, clima))
        .sorted(Comparator.comparingDouble(RotaComparada::pontuacao).thenComparingInt(RotaComparada::minutos))
        .toList();
  }

  private RotaComparada comPontuacao(
      RotaComparada rota,
      PesosCriterio pesos,
      double maxMin,
      double maxCusto,
      double maxCo2,
      String clima
  ) {
    double nTempo = rota.minutos() / maxMin;
    double nCusto = rota.custoBrl() / maxCusto;
    double nCo2 = rota.co2g() / maxCo2;
    int riscoBase = rota.riscoViario() == null ? 0 : rota.riscoViario().pesoOrdenacao();
    double nRisco = (riscoBase + pesoClimaAtivo(rota.modal(), clima)) / 5.0;
    double score = pesos.tempo() * nTempo
        + pesos.custo() * nCusto
        + pesos.co2() * nCo2
        + pesos.risco() * nRisco;
    score = Math.round(score * 1000.0) / 1000.0;

    List<String> notas = new ArrayList<>(rota.notas());
    notas.add(0, String.format(
        "Score multiobjetivo %.3f (pesos tempo=%.2f custo=%.2f CO₂=%.2f risco=%.2f).",
        score, pesos.tempo(), pesos.custo(), pesos.co2(), pesos.risco()
    ));

    return new RotaComparada(
        rota.modal(),
        rota.rotulo(),
        rota.km(),
        rota.minutos(),
        rota.custoBrl(),
        rota.co2g(),
        rota.calorias(),
        rota.trajeto(),
        rota.selos(),
        List.copyOf(notas),
        rota.acessivel(),
        rota.fonte(),
        rota.riscoViario(),
        score
    );
  }

  private static int pesoClimaAtivo(String modal, String clima) {
    if (!"pe".equals(modal) && !"bicicleta".equals(modal)) {
      return 0;
    }
    if ("chuva".equals(clima)) {
      return 2;
    }
    if ("calor".equals(clima)) {
      return 1;
    }
    return 0;
  }

  private RotaComparada rotaDoModal(Modal modal, Lugar origem, Lugar destino, Contexto contexto) {
    CorredorService.ParBusca busca = corredor.caminhosComparados(modal, origem, destino);
    if (busca != null && busca.dijkstra().encontrado()) {
      return rotaDoGrafo(modal, origem, destino, contexto, busca);
    }
    if (!propriedades.googleHabilitado()) {
      return rotaSimulada(modal, origem, destino, contexto);
    }
    TrechoGoogle google = googleRotas.pedir(modal, origem, destino);
    if (google == null || google.trajeto() == null || google.trajeto().size() < 2) {
      return rotaSimulada(modal, origem, destino, contexto);
    }
    int minutos = aplicarMultiplicadores(modal, google.minutos(), contexto);
    return montarRota(modal, origem, destino, google.km(), minutos, google.trajeto(), "google", contexto, List.of());
  }

  private RotaComparada rotaDoGrafo(
      Modal modal,
      Lugar origem,
      Lugar destino,
      Contexto contexto,
      CorredorService.ParBusca busca
  ) {
    var dijkstra = busca.dijkstra();
    var astar = busca.astar();
    int minutos = aplicarMultiplicadores(modal, minutosEstimados(modal, dijkstra.km()), contexto);
    List<String> extras = new ArrayList<>();
    extras.add(String.format(
        "Dijkstra no corredor Sé→Piedade: caminho com %d nós; visitou %d de V=%d (E=%d). "
            + "Complexidade com heap: O((V+E) log V).",
        dijkstra.caminho().size(),
        dijkstra.nosVisitados(),
        dijkstra.nosGrafo(),
        dijkstra.arestasGrafo()
    ));
    if (astar != null && astar.encontrado()) {
      extras.add(String.format(
          "A* (heurística Haversine admissível): visitou %d nós%s.",
          astar.nosVisitados(),
          astar.nosVisitados() <= dijkstra.nosVisitados()
              ? " — tipicamente expande menos que Dijkstra"
              : ""
      ));
    }
    extras.add(String.format(
        "Snap: %s → %s.",
        busca.origemSnap().nome(),
        busca.destinoSnap().nome()
    ));
    return montarRota(
        modal,
        origem,
        destino,
        dijkstra.km(),
        minutos,
        dijkstra.trajeto(),
        "dijkstra",
        contexto,
        extras
    );
  }

  private RotaComparada rotaSimulada(Modal modal, Lugar origem, Lugar destino, Contexto contexto) {
    double[] de = {origem.lat(), origem.lng()};
    double[] para = {destino.lat(), destino.lng()};
    double linhaReta = Geografia.distanciaHaversineKm(de, para);
    double km = Geografia.arredondar1(linhaReta * catalogo.fatorRede(modal.getCodigo()));
    List<double[]> trajeto;
    if (modal.ehTransitoPublico()) {
      double curva = modal == Modal.METRO ? 0.002 : modal == Modal.BRT ? 0.003 : 0.004;
      trajeto = Geografia.trajetoViaHub(de, CatalogoService.CIDADE.hubColetivo(), para, curva);
    } else {
      trajeto = Geografia.trajetoCurvo(de, para, curvaturaDoModal(modal));
    }
    int minutos = aplicarMultiplicadores(modal, minutosEstimados(modal, km), contexto);
    return montarRota(modal, origem, destino, km, minutos, trajeto, "simulacao", contexto, List.of());
  }

  private RotaComparada montarRota(
      Modal modal,
      Lugar origem,
      Lugar destino,
      double km,
      int minutos,
      List<double[]> trajeto,
      String fonte,
      Contexto contexto,
      List<String> notasExtras
  ) {
    RiscoViario risco = riscoViario.avaliar(modal, origem, destino);
    List<String> notas = new ArrayList<>();
    if (notasExtras != null) {
      notas.addAll(notasExtras);
    }
    notas.addAll(notasDoModal(modal, origem, destino, km, fonte, contexto));
    if (risco.resumo() != null && !risco.resumo().isBlank()) {
      notas.add(0, risco.resumo());
    }
    boolean acessivel = modal == Modal.METRO
        || (modal.ehTransitoPublico()
            && Boolean.TRUE.equals(origem.metro())
            && Boolean.TRUE.equals(destino.metro()));
    return new RotaComparada(
        modal.getCodigo(),
        modal.getRotulo(),
        km,
        minutos,
        custoDoModal(modal, km),
        (int) Math.round(km * catalogo.co2PorKm(modal.getCodigo())),
        (int) Math.round(km * catalogo.kcalPorKm(modal.getCodigo())),
        trajeto,
        selosDoModal(modal, origem, destino, km, risco.inviavel()),
        notas,
        acessivel,
        fonte,
        risco,
        null
    );
  }

  private int minutosEstimados(Modal modal, double km) {
    int espera = switch (modal) {
      case COLETIVO -> 8;
      case BRT -> 6;
      case METRO -> 5;
      case CARRO, APLICATIVO, ELETRICO -> 4;
      default -> 0;
    };
    return Math.max(4, (int) Math.round((km / catalogo.velocidadeKmh(modal.getCodigo())) * 60 + espera));
  }

  private int aplicarMultiplicadores(Modal modal, int minutosBase, Contexto contexto) {
    double fator = fatorHorario(modal, contexto.horario()) * fatorClima(modal, contexto.clima());
    return Math.max(4, (int) Math.round(minutosBase * fator));
  }

  private double fatorHorario(Modal modal, String horario) {
    var fatores = catalogo.fatores();
    if (modal.ehMotor()) {
      return fatores.fatorHorarioMotor().getOrDefault(horario, 1.0);
    }
    if (modal == Modal.METRO) {
      return switch (horario) {
        case "tarde" -> 1.10;
        case "noite" -> 1.15;
        default -> 1.05;
      };
    }
    if (modal.ehTransitoPublico()) {
      return fatores.fatorHorarioTransito().getOrDefault(horario, 1.0);
    }
    if (modal.ehAtivo() && "noite".equals(horario)) {
      return 1.05;
    }
    return 1.0;
  }

  private double fatorClima(Modal modal, String clima) {
    var fatores = catalogo.fatores();
    if (modal.ehAtivo()) {
      double base = fatores.fatorClimaAtivo().getOrDefault(clima, 1.0);
      if ("chuva".equals(clima) && modal == Modal.BICICLETA) {
        return Math.max(base, 1.5);
      }
      if ("chuva".equals(clima) && modal == Modal.PE) {
        return Math.max(base, 1.4);
      }
      return base;
    }
    if (modal.ehTransitoPublico() && "chuva".equals(clima)) {
      return 1.1;
    }
    return fatores.fatorClimaMotor().getOrDefault(clima, 1.0);
  }

  private double custoDoModal(Modal modal, double km) {
    CustoModal regra = catalogo.custo(modal.getCodigo());
    return Math.round((regra.fixo() + regra.porKm() * km) * 100.0) / 100.0;
  }

  private static List<SeloOds> selosDoModal(
      Modal modal,
      Lugar origem,
      Lugar destino,
      double km,
      boolean inviavel
  ) {
    if (modal.ehAtivo()) {
      List<SeloOds> lista = new ArrayList<>(List.of(
          new SeloOds("11", "11.2"),
          new SeloOds("13", "13.3"),
          new SeloOds("3", "atividade física")
      ));
      if (km < 8 && !inviavel) {
        lista.add(new SeloOds("3", "3.6"));
      }
      return lista;
    }
    if (modal.ehTransitoPublico()) {
      List<SeloOds> lista = new ArrayList<>(List.of(
          new SeloOds("11", "11.2"),
          new SeloOds("13", "13.3"),
          new SeloOds("7", "7.2")
      ));
      if (modal == Modal.METRO || (Boolean.TRUE.equals(origem.metro()) && Boolean.TRUE.equals(destino.metro()))) {
        lista.add(new SeloOds("10", "10.2"));
      }
      if (modal == Modal.BRT) {
        lista.add(new SeloOds("9", "9.1"));
      }
      return lista;
    }
    if (modal == Modal.ELETRICO) {
      return List.of(
          new SeloOds("7", "7.2"),
          new SeloOds("13", "13.3"),
          new SeloOds("11", "11.6"),
          new SeloOds("9", "9.1")
      );
    }
    return List.of(
        new SeloOds("11", "11.6"),
        new SeloOds("3", "3.6")
    );
  }

  private static List<String> notasDoModal(
      Modal modal,
      Lugar origem,
      Lugar destino,
      double km,
      String fonte,
      Contexto contexto
  ) {
    List<String> lista = new ArrayList<>();
    if ("google".equals(fonte)) {
      lista.add("Distância, tempo e traçado vêm da Routes API do Google.");
    }
    if ("dijkstra".equals(fonte)) {
      lista.add("Traçado pelo grafo acadêmico do corredor (Dijkstra); pesos de aresta variam por modal.");
    }
    lista.add(notaHorario(contexto.horario()));
    if ("chuva".equals(contexto.clima())) {
      lista.add("Clima com chuva: tempo ajustado; a pé e bicicleta perdem atratividade.");
    }
    if ("calor".equals(contexto.clima())) {
      lista.add("Calor elevado: deslocamento ativo fica um pouco mais lento e exigente.");
    }
    if (modal == Modal.PE && km > 5) {
      lista.add("Distância longa a pé: compare com bike ou transporte público.");
    }
    if (modal == Modal.BICICLETA && Boolean.FALSE.equals(origem.ciclovia()) && Boolean.FALSE.equals(destino.ciclovia())) {
      lista.add("Trecho com pouca ciclovia mapeada no entorno.");
    }
    if (modal == Modal.COLETIVO) {
      lista.add("Ônibus convencional da RMR; pode combinar com metrô/VLT em parte do trajeto.");
    }
    if (modal == Modal.BRT) {
      lista.add("BRT: corredor exclusivo estimado — menos afetado pelo congestionamento de superfície.");
    }
    if (modal == Modal.METRO) {
      lista.add("Metrô/VLT elétrico (ODS 7.2): menor emissão por km-passageiro que ônibus a diesel.");
      if (Boolean.TRUE.equals(origem.metro()) && Boolean.TRUE.equals(destino.metro())) {
        lista.add("Origem e destino têm estação próxima no mapa.");
      }
    }
    if (modal == Modal.APLICATIVO) {
      lista.add("App de carro (estilo Uber/99): custo por km maior que carro próprio; emissão semelhante.");
    }
    if (modal == Modal.ELETRICO) {
      lista.add(
          "Carro elétrico: CO₂ da rede elétrica (~50 g/km) e custo de energia. "
              + "Assume carga em casa ou no destino — não modela parada em eletroposto no trajeto."
      );
    }
    if (modal == Modal.CARRO) {
      lista.add("Carro a combustão: baseline do painel (CO₂ evitado em relação a este modal).");
    }
    if (modal.ehTransitoPublico() && "simulacao".equals(fonte)) {
      lista.add("Traçado estimado para este trecho de transporte público.");
    }
    return lista;
  }

  private static String notaHorario(String horario) {
    if ("tarde".equals(horario)) {
      return "Horário da tarde: tempo de carro, app e ônibus/BRT aumentado pelo congestionamento estimado.";
    }
    if ("noite".equals(horario)) {
      return "Horário noturno: menor frequência no ônibus/BRT e ajuste leve no tempo dos demais modos.";
    }
    return "Horário da manhã: ajuste moderado de tráfego no carro, app e transporte de superfície.";
  }

  private static double curvaturaDoModal(Modal modal) {
    if (modal == Modal.PE) {
      return 0.002;
    }
    if (modal == Modal.BICICLETA) {
      return -0.006;
    }
    if (modal == Modal.APLICATIVO) {
      return 0.008;
    }
    if (modal == Modal.ELETRICO) {
      return 0.009;
    }
    return 0.01;
  }

  private record Contexto(String horario, String clima) {}
}
