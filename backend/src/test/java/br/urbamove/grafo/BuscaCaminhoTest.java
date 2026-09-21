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
}
