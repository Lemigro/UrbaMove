package br.urbamove.model;

public record RespostaClima(
    String clima,
    double temperaturaC,
    double precipitacaoMm,
    int codigoTempo,
    String descricao
) {}
