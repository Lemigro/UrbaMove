package br.urbamove.grafo;

import java.util.List;

/** Resultado de Dijkstra ou A* sobre o corredor. */
public record ResultadoBusca(
    String algoritmo,
    List<String> caminho,
    List<double[]> trajeto,
    double km,
    int nosVisitados,
    int nosGrafo,
    int arestasGrafo
) {

  public boolean encontrado() {
    return caminho != null && caminho.size() >= 2 && Double.isFinite(km);
  }
}
