package br.urbamove.model;

import java.util.Map;

public record Fatores(
    Map<String, Double> co2GPorKm,
    Map<String, Double> kcalPorKm,
    Map<String, Double> velocidadeKmh,
    Map<String, CustoModal> custoBrl,
    Map<String, Double> fatorRede
) {}
