package br.urbamove.model;

import java.util.List;

public record EstatisticasSemana(
    List<ViagemSalva> viagens,
    double kgEvitado,
    double kmAtivos,
    int viagensColetivo
) {}
