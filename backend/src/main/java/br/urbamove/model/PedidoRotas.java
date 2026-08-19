package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoRotas(Lugar origem, Lugar destino, Boolean sustentavelPrimeiro) {

  public boolean sustentavelPrimeiroOuPadrao() {
    return sustentavelPrimeiro == null || sustentavelPrimeiro;
  }
}
