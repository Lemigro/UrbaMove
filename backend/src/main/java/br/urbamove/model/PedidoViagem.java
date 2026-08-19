package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoViagem(Lugar origem, Lugar destino, String modal) {}
