package br.urbamove.model;

import java.util.List;

/** Escopo acadêmico do corredor Sé → Igreja da Piedade. */
public record Corredor(
    String id,
    String nome,
    String descricao,
    Lugar origemPadrao,
    Lugar destinoPadrao,
    double[] bbox,
    int nos,
    int arestas,
    String algoritmoPadrao,
    List<PontoMapa> ancoras
) {}
