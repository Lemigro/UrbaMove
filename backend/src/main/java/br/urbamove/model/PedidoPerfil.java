package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoPerfil(String nome, String email, Double metaSemanalKg) {}
