package br.urbamove.model;

import java.util.List;

public record TrechoGoogle(double km, int minutos, List<double[]> trajeto) {}
