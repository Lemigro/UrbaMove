package br.urbamove.grafo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import br.urbamove.model.Modal;
import br.urbamove.service.CatalogoService;
import br.urbamove.service.Geografia;

/**
 * Dijkstra e A* sobre o grafo do corredor.
 * Complexidade típica com heap binário: O((V + E) log V).
 */
public final class BuscaCaminho {

  private BuscaCaminho() {}

  public static ResultadoBusca dijkstra(GrafoCorredorSePiedade grafo, String origem, String destino, Modal modal) {
    return buscar(grafo, origem, destino, modal, false, "dijkstra");
  }

  public static ResultadoBusca aEstrela(GrafoCorredorSePiedade grafo, String origem, String destino, Modal modal) {
    return buscar(grafo, origem, destino, modal, true, "astar");
  }

  private static ResultadoBusca buscar(
      GrafoCorredorSePiedade grafo,
      String origem,
      String destino,
      Modal modal,
      boolean usarHeuristica,
      String nomeAlgoritmo
  ) {
    if (grafo.no(origem) == null || grafo.no(destino) == null) {
      return vazio(nomeAlgoritmo, grafo);
    }
    if (origem.equals(destino)) {
      NoGrafo unico = grafo.no(origem);
      return new ResultadoBusca(
          nomeAlgoritmo,
          List.of(origem),
          List.of(unico.coordenada()),
          0,
          1,
          grafo.quantidadeNos(),
          grafo.quantidadeArestas()
      );
    }

    ToDoubleFunction<GrafoCorredorSePiedade.Vizinho> peso = v -> pesoAresta(v, modal);
    Map<String, Double> dist = new HashMap<>();
    Map<String, String> anterior = new HashMap<>();
    Set<String> fechado = new HashSet<>();
    PriorityQueue<Estado> abertos = new PriorityQueue<>(Comparator.comparingDouble(Estado::f));

    for (NoGrafo no : grafo.nos()) {
      dist.put(no.id(), Double.POSITIVE_INFINITY);
    }
    dist.put(origem, 0.0);
    abertos.add(new Estado(origem, 0.0, usarHeuristica ? heuristica(grafo, origem, destino) : 0.0));

    int visitados = 0;
    while (!abertos.isEmpty()) {
      Estado atual = abertos.poll();
      if (fechado.contains(atual.id())) {
        continue;
      }
      fechado.add(atual.id());
      visitados++;
      if (atual.id().equals(destino)) {
        break;
      }
      for (GrafoCorredorSePiedade.Vizinho viz : grafo.vizinhos(atual.id())) {
        if (fechado.contains(viz.id())) {
          continue;
        }
        double candidato = dist.get(atual.id()) + peso.applyAsDouble(viz);
        if (candidato < dist.get(viz.id())) {
          dist.put(viz.id(), candidato);
          anterior.put(viz.id(), atual.id());
          double h = usarHeuristica ? heuristica(grafo, viz.id(), destino) : 0.0;
          abertos.add(new Estado(viz.id(), candidato, candidato + h));
        }
      }
    }

    if (!anterior.containsKey(destino) && !origem.equals(destino)) {
      return vazio(nomeAlgoritmo, grafo);
    }

    List<String> caminho = reconstruir(anterior, origem, destino);
    List<double[]> trajeto = new ArrayList<>();
    for (String id : caminho) {
      trajeto.add(grafo.no(id).coordenada());
    }
    double km = Geografia.arredondar1(kmGeografico(grafo, caminho));
    return new ResultadoBusca(
        nomeAlgoritmo,
        caminho,
        trajeto,
        km,
        visitados,
        grafo.quantidadeNos(),
        grafo.quantidadeArestas()
    );
  }

  public static final double LAMBDA_ODS9 = 0.25;
  public static final double LAMBDA_ODS11 = 0.25;

  /** Função de custo: km do perfil do modal, penalizado pelos indicadores ODS 9 e ODS 11. */
  public static double pesoAresta(GrafoCorredorSePiedade.Vizinho viz, Modal modal) {
    return pesoPerfil(viz, modal)
        * (1 + LAMBDA_ODS9 * deficitInfraestrutura(viz, modal) + LAMBDA_ODS11 * CatalogoService.co2Relativo(modal));
  }

  /** ODS 9: falta de ciclovia (modos ativos) ou de parada (coletivos) perto do trecho. */
  private static double deficitInfraestrutura(GrafoCorredorSePiedade.Vizinho viz, Modal modal) {
    if (modal.ehAtivo()) {
      return viz.deficitCiclovia();
    }
    return modal.ehTransitoPublico() ? viz.deficitParada() : 0;
  }

  private static double pesoPerfil(GrafoCorredorSePiedade.Vizinho viz, Modal modal) {
    double base = viz.km();
    if (modal.ehAtivo() && viz.litoranea()) {
      return base * 0.88;
    }
    if (modal.ehMotor() && viz.interior()) {
      return base * 0.90;
    }
    if (modal.ehTransitoPublico() && viz.interior()) {
      return base * 0.92;
    }
    if (modal.ehAtivo() && viz.interior()) {
      return base * 1.08;
    }
    return base;
  }

  private static double kmGeografico(GrafoCorredorSePiedade grafo, List<String> caminho) {
    double total = 0;
    for (int i = 0; i < caminho.size() - 1; i++) {
      String de = caminho.get(i);
      String para = caminho.get(i + 1);
      for (GrafoCorredorSePiedade.Vizinho viz : grafo.vizinhos(de)) {
        if (viz.id().equals(para)) {
          total += viz.km();
          break;
        }
      }
    }
    return total;
  }

  private static double heuristica(GrafoCorredorSePiedade grafo, String de, String para) {
    NoGrafo a = grafo.no(de);
    NoGrafo b = grafo.no(para);
    if (a == null || b == null) {
      return 0;
    }
    // Admissível e consistente: todo peso de aresta é maior ou igual à linha reta (ver teste).
    return Geografia.distanciaHaversineKm(a.coordenada(), b.coordenada());
  }

  private static List<String> reconstruir(Map<String, String> anterior, String origem, String destino) {
    List<String> caminho = new ArrayList<>();
    String atual = destino;
    while (atual != null) {
      caminho.add(atual);
      if (atual.equals(origem)) {
        break;
      }
      atual = anterior.get(atual);
    }
    Collections.reverse(caminho);
    return caminho;
  }

  private static ResultadoBusca vazio(String algoritmo, GrafoCorredorSePiedade grafo) {
    return new ResultadoBusca(
        algoritmo,
        List.of(),
        List.of(),
        Double.NaN,
        0,
        grafo.quantidadeNos(),
        grafo.quantidadeArestas()
    );
  }

  private record Estado(String id, double g, double f) {}
}
