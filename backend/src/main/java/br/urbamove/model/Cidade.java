package br.urbamove.model;

import java.util.List;

public record Cidade(
    String nome,
    double[] centro,
    int zoom,
    double[] hubColetivo,
    List<String> municipios
) {}
