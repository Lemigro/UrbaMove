package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoEdicaoViagem(String origemNome, String destinoNome) {}
