package br.urbamove.model;

import java.util.List;

public record Catalogo(
    Cidade cidade,
    List<ConteudoOds> ods,
    List<CamadaMapa> camadas,
    Fatores fatores,
    boolean googleRotas,
    Corredor corredor
) {}
