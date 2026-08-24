package br.urbamove.model;

/** Pesos normalizados (somam 1.0) dos critérios multiobjetivo. Quanto menor o score, melhor a rota. */
public record PesosCriterio(double tempo, double custo, double co2, double risco) {

  public PesosCriterio {
    if (tempo < 0 || custo < 0 || co2 < 0 || risco < 0) {
      throw new IllegalArgumentException("Pesos não podem ser negativos.");
    }
  }
}
