package br.urbamove.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CamadaMapa(
    String id,
    String tipo,
    String nome,
    String detalhe,
    List<List<double[]>> trajetos,
    List<PontoMapa> pontos
) {}
