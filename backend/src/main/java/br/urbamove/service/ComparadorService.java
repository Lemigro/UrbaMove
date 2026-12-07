package br.urbamove.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.grafo.BuscaMultimodal;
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

    // Score fica só no campo pontuacao — o card do front explica em linguagem simples.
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
        rota.notas(),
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

  private RotaComparada rotaMultimodal(
      Lugar origem,
      Lugar destino,
      Contexto contexto,
      BuscaMultimodal.Resultado caminho
  ) {
    var grafo = corredor.grafo();
    List<double[]> trajeto = new ArrayList<>();
    String anterior = null;
    for (BuscaMultimodal.Estado estado : caminho.estados()) {
      if (!estado.no().equals(anterior)) {
        trajeto.add(grafo.no(estado.no()).coordenada());
        anterior = estado.no();
      }
    }
    List<String> extras = List.of(String.format(
        "A pé + ônibus: embarque em %s e desembarque em %s (%d embarque(s), com caminhada até a parada).",
        grafo.no(caminho.embarques().getFirst()).nome(),
        grafo.no(caminho.desembarques().getLast()).nome(),
        caminho.embarques().size()
    ));
    int minutos = aplicarMultiplicadores(Modal.COLETIVO, (int) Math.round(caminho.minutos()), contexto);
    return montarRota(
        Modal.COLETIVO, origem, destino, caminho.km(), minutos, trajeto, "dijkstra", contexto, extras);
  }

  private RotaComparada rotaIntegrada(
      Lugar origem,
      Lugar destino,
      Contexto contexto,
      BuscaMultimodal.Resultado caminho
  ) {
    var grafo = corredor.grafo();
    var estados = caminho.estados();
    List<double[]> trajeto = new ArrayList<>();
    List<String> trechos = new ArrayList<>();
    String anterior = null;
    int inicio = 0;
    for (int i = 0; i < estados.size(); i++) {
      String no = estados.get(i).no();
      if (!no.equals(anterior)) {
        trajeto.add(BuscaMultimodal.no(grafo, no).coordenada());
        anterior = no;
      }
      boolean fimDoTrecho = i + 1 == estados.size() || estados.get(i + 1).camada() != estados.get(i).camada();
      if (fimDoTrecho) {
        String de = estados.get(inicio).no();
        if (!de.equals(no)) {
          String meio = switch (estados.get(i).camada()) {
            case METRO -> "metrô";
            case ONIBUS, ONIBUS_DEPOIS -> "ônibus";
            default -> "a pé";
          };
          trechos.add(meio + " até " + BuscaMultimodal.no(grafo, no).nome());
        }
        inicio = i + 1;
      }
    }
    int minutos = aplicarMultiplicadores(Modal.METRO, (int) Math.round(caminho.minutos()), contexto);
    return montarRota(Modal.METRO, origem, destino, caminho.km(), minutos, trajeto, "dijkstra", contexto,
        List.of("Integração: " + String.join(" → ", trechos) + "."));
  }

  private RotaComparada rotaDoModal(Modal modal, Lugar origem, Lugar destino, Contexto contexto) {
    if (modal == Modal.COLETIVO) {
      BuscaMultimodal.Resultado caminho = corredor.caminhoMultimodal(origem, destino);
      if (caminho != null) {
        return rotaMultimodal(origem, destino, contexto, caminho);
      }
    }
    if (modal == Modal.METRO) {
      BuscaMultimodal.Resultado caminho = corredor.caminhoIntegrado(origem, destino);
      if (caminho != null) {
        return rotaIntegrada(origem, destino, contexto, caminho);
      }
    }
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
        "Caminho no grafo do corredor: %d pontos (%s → %s).",
        dijkstra.caminho().size(),
        busca.origemSnap().nome(),
        busca.destinoSnap().nome()
    ));
    if (astar != null && astar.encontrado()) {
      extras.add(String.format(
          "Comparativo acadêmico: A* explorou %d nós; Dijkstra explorou %d.",
          astar.nosVisitados(),
          dijkstra.nosVisitados()
      ));
    }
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
      case METRO -> 15;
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
    String horario = notaHorarioParaModal(modal, contexto.horario());
    if (horario != null) {
      lista.add(horario);
    }
    if ("chuva".equals(contexto.clima()) && (modal.ehAtivo() || modal.ehTransitoPublico())) {
      lista.add(
          modal.ehAtivo()
              ? "Com chuva, o tempo a pé ou de bike sobe — vale comparar com o coletivo."
              : "Com chuva, o tempo do coletivo pode subir um pouco."
      );
    }
    if ("calor".equals(contexto.clima()) && modal.ehAtivo()) {
      lista.add("No calor, ir a pé ou de bike fica um pouco mais lento.");
    }
    if (modal == Modal.PE && km > 5) {
      lista.add("Trecho longo a pé — bike ou coletivo costumam ser mais confortáveis.");
    }
    if (modal == Modal.BICICLETA && Boolean.FALSE.equals(origem.ciclovia()) && Boolean.FALSE.equals(destino.ciclovia())) {
      lista.add("Pouca ciclovia mapeada perto da origem e do destino.");
    }
    if (modal == Modal.COLETIVO) {
      lista.add("Ônibus da RMR; em parte do trajeto pode haver combinação com metrô/VLT.");
    }
    if (modal == Modal.BRT) {
      lista.add("BRT em corredor exclusivo — em geral menos preso no trânsito da superfície.");
    }
    if (modal == Modal.METRO) {
      lista.add("Metrô/VLT elétrico: em geral emite menos CO₂ por pessoa que o ônibus a diesel.");
      if (Boolean.TRUE.equals(origem.metro()) && Boolean.TRUE.equals(destino.metro())) {
        lista.add("Há estação próxima na origem e no destino.");
      }
    }
    if (modal == Modal.APLICATIVO) {
      lista.add("App de carro: costuma sair mais caro por km que o carro próprio.");
    }
    if (modal == Modal.ELETRICO) {
      lista.add("Carro elétrico: considera energia da rede; não inclui parada em eletroposto no meio do caminho.");
    }
    if (modal == Modal.CARRO) {
      lista.add("Usado como referência do painel: o CO₂ evitado compara as outras opções com o carro.");
    }
    if ("google".equals(fonte)) {
      lista.add("Distância e tempo vindos do Google Routes.");
    }
    if ("simulacao".equals(fonte) && modal.ehTransitoPublico()) {
      lista.add("Traçado estimado para este trecho de transporte público.");
    }
    return lista;
  }

  /** Só menciona horário quando ele realmente mexe no modal. */
  private static String notaHorarioParaModal(Modal modal, String horario) {
    if ("tarde".equals(horario) && (modal.ehMotor() || modal == Modal.COLETIVO || modal == Modal.BRT)) {
      return "À tarde o trânsito costuma piorar o tempo deste modo.";
    }
    if ("noite".equals(horario) && (modal == Modal.COLETIVO || modal == Modal.BRT)) {
      return "À noite a frequência do coletivo costuma cair — o tempo estimado sobe um pouco.";
    }
    if ("manha".equals(horario) && modal.ehMotor()) {
      return "De manhã o tempo de carro/app já inclui um pouco de trânsito.";
    }
    return null;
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
