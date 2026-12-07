package br.urbamove.grafo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.urbamove.service.Geografia;

/**
 * Linha Sul do Metrô do Recife (coordenadas do OpenStreetMap) e sua ligação com o corredor.
 * "terminal" marca as estações com Terminal Integrado (SEI), onde se troca entre metrô e ônibus.
 * Largo da Paz fica de fora por não ter coordenada na base usada.
 */
final class RedeMetro {

  record Estacao(String id, String nome, double lat, double lng, boolean terminal) {}

  private static final int LIGACOES_POR_ESTACAO = 2;

  private static final List<Estacao> ESTACOES = List.of(
      new Estacao("m_recife", "Estação Recife", -8.0691737, -34.8853656, true),
      new Estacao("m_joana", "Joana Bezerra", -8.0732099, -34.8953949, true),
      new Estacao("m_imbiribeira", "Imbiribeira", -8.0902049, -34.9075129, false),
      new Estacao("m_falcao", "Antônio Falcão", -8.1098917, -34.9090843, false),
      new Estacao("m_shopping", "Shopping", -8.1162006, -34.9105544, false),
      new Estacao("m_tancredo", "Tancredo Neves", -8.1222673, -34.9118225, true),
      new Estacao("m_aeroporto", "Aeroporto", -8.1341737, -34.9146661, true),
      new Estacao("m_porta_larga", "Porta Larga", -8.1470626, -34.9176151, false),
      new Estacao("m_guararapes", "Monte dos Guararapes", -8.1544625, -34.9201896, false),
      new Estacao("m_prazeres", "Prazeres", -8.1611032, -34.9267699, true),
      new Estacao("m_cajueiro", "Cajueiro Seco", -8.1683987, -34.9340785, true));

  private final Map<String, Estacao> estacoes = new LinkedHashMap<>();
  private final Map<String, NoGrafo> nos = new LinkedHashMap<>();
  /** Ligações entre cada estação e os vértices mais próximos do corredor (a pé; ônibus só em terminal). */
  private final Map<String, List<GrafoCorredorSePiedade.Vizinho>> acessos = new LinkedHashMap<>();
  private final Map<String, List<GrafoCorredorSePiedade.Vizinho>> trilhos = new LinkedHashMap<>();

  RedeMetro(GrafoCorredorSePiedade grafo) {
    for (NoGrafo no : grafo.nos()) {
      nos.put(no.id(), no);
    }
    for (Estacao estacao : ESTACOES) {
      estacoes.put(estacao.id(), estacao);
      nos.put(estacao.id(), new NoGrafo(estacao.id(), estacao.nome(), estacao.lat(), estacao.lng()));
    }
    for (Estacao estacao : ESTACOES) {
      NoGrafo daEstacao = nos.get(estacao.id());
      grafo.nos().stream()
          .sorted(Comparator.comparingDouble(
              (NoGrafo n) -> Geografia.distanciaHaversineKm(n.coordenada(), daEstacao.coordenada())))
          .limit(LIGACOES_POR_ESTACAO)
          .forEach(n -> ligar(acessos, daEstacao, n));
    }
    for (int i = 0; i + 1 < ESTACOES.size(); i++) {
      ligar(trilhos, nos.get(ESTACOES.get(i).id()), nos.get(ESTACOES.get(i + 1).id()));
    }
  }

  private void ligar(Map<String, List<GrafoCorredorSePiedade.Vizinho>> mapa, NoGrafo a, NoGrafo b) {
    double km = Geografia.arredondar1(Geografia.distanciaHaversineKm(a.coordenada(), b.coordenada()) * 1.15);
    boolean trilho = mapa == trilhos;
    mapa.computeIfAbsent(a.id(), chave -> new ArrayList<>()).add(vizinho(b, km, a, trilho));
    mapa.computeIfAbsent(b.id(), chave -> new ArrayList<>()).add(vizinho(a, km, b, trilho));
  }

  /** Metrô tem via própria (sem déficit de infraestrutura); os acessos usam os dados do OpenStreetMap. */
  private static GrafoCorredorSePiedade.Vizinho vizinho(NoGrafo para, double km, NoGrafo de, boolean trilho) {
    double ciclovia = trilho ? 0 : media(
        InfraestruturaUrbana.metrosAteCiclovia(de.coordenada()), InfraestruturaUrbana.metrosAteCiclovia(para.coordenada()));
    double parada = trilho ? 0 : media(
        InfraestruturaUrbana.metrosAteParada(de.coordenada()), InfraestruturaUrbana.metrosAteParada(para.coordenada()));
    return new GrafoCorredorSePiedade.Vizinho(para.id(), km, false, false, ciclovia, parada);
  }

  private static double media(double metrosA, double metrosB) {
    return (InfraestruturaUrbana.deficit(metrosA) + InfraestruturaUrbana.deficit(metrosB)) / 2;
  }

  NoGrafo no(String id) {
    return nos.get(id);
  }

  boolean ehEstacao(String id) {
    return estacoes.containsKey(id);
  }

  boolean ehTerminal(String id) {
    Estacao estacao = estacoes.get(id);
    return estacao != null && estacao.terminal();
  }

  List<GrafoCorredorSePiedade.Vizinho> acessos(String id) {
    return acessos.getOrDefault(id, List.of());
  }

  List<GrafoCorredorSePiedade.Vizinho> trilhos(String id) {
    return trilhos.getOrDefault(id, List.of());
  }
}
