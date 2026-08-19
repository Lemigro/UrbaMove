package br.urbamove.model;

import java.util.List;

public record ConteudoOds(
    String codigo,
    String nome,
    String cor,
    String papel,
    String resumo,
    List<MetaOds> metas
) {}
