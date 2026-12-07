package br.urbamove.grafo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import br.urbamove.model.Modal;

class BuscaCaminhoTest {

  private final GrafoCorredorSePiedade grafo = new GrafoCorredorSePiedade();

  @Test
  void dijkstraEncontraCaminhoSePiedade() {
    ResultadoBusca r = BuscaCaminho.dijkstra(
        grafo,
        GrafoCorredorSePiedade.ID_SE,
        GrafoCorredorSePiedade.ID_PIEDADE,
        Modal.PE
    );
    assertTrue(r.encontrado());
    assertEquals(GrafoCorredorSePiedade.ID_SE, r.caminho().getFirst());
    assertEquals(GrafoCorredorSePiedade.ID_PIEDADE, r.caminho().getLast());
    assertTrue(r.km() > 10 && r.km() < 25);
    assertTrue(r.nosVisitados() >= r.caminho().size());
  }

  @Test
  void aEstrelaNaoExpandeMaisQueDijkstraNoCorredor() {
    ResultadoBusca d = BuscaCaminho.dijkstra(
        grafo, GrafoCorredorSePiedade.ID_SE, GrafoCorredorSePiedade.ID_PIEDADE, Modal.CARRO
    );
    ResultadoBusca a = BuscaCaminho.aEstrela(
        grafo, GrafoCorredorSePiedade.ID_SE, GrafoCorredorSePiedade.ID_PIEDADE, Modal.CARRO
    );
    assertTrue(d.encontrado() && a.encontrado());
    assertEquals(d.km(), a.km(), 0.05);
    assertTrue(a.nosVisitados() <= d.nosVisitados());
  }

  @Test
  void aEstrelaEncontraOMesmoCustoQueDijkstraEmTodosOsPares() {
    for (Modal modal : Modal.values()) {
      for (NoGrafo origem : grafo.nos()) {
        for (NoGrafo destino : grafo.nos()) {
          if (origem.id().equals(destino.id())) {
            continue;
          }
          ResultadoBusca d = BuscaCaminho.dijkstra(grafo, origem.id(), destino.id(), modal);
          ResultadoBusca a = BuscaCaminho.aEstrela(grafo, origem.id(), destino.id(), modal);
          assertEquals(custoDoCaminho(d.caminho(), modal), custoDoCaminho(a.caminho(), modal), 1e-9,
              modal + " " + origem.id() + "->" + destino.id());
        }
      }
    }
  }

  private double custoDoCaminho(java.util.List<String> caminho, Modal modal) {
    double total = 0;
    for (int i = 0; i < caminho.size() - 1; i++) {
      String para = caminho.get(i + 1);
      for (GrafoCorredorSePiedade.Vizinho viz : grafo.vizinhos(caminho.get(i))) {
        if (viz.id().equals(para)) {
          total += BuscaCaminho.pesoAresta(viz, modal);
          break;
        }
      }
    }
    return total;
  }
}
