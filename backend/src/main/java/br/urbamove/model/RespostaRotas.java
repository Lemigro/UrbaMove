package br.urbamove.model;

import java.util.List;

public record RespostaRotas(Lugar origem, Lugar destino, List<RotaComparada> rotas) {}
