package br.urbamove.model;

import java.util.List;

public record RotaComparada(
    String modal,
    String rotulo,
    double km,
    int minutos,
    double custoBrl,
    int co2g,
    int calorias,
    List<double[]> trajeto,
    List<SeloOds> selos,
    List<String> notas,
    boolean acessivel,
    String fonte,
    RiscoViario riscoViario,
    Double pontuacao
) {}
