package br.urbamove.grafo;

/** Nó do grafo do corredor Sé → Igreja da Piedade. */
public record NoGrafo(String id, String nome, double lat, double lng) {

  public double[] coordenada() {
    return new double[] {lat, lng};
  }
}
