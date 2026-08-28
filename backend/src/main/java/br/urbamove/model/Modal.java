package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Modal {
  PE("pe", "A pé", "WALK"),
  BICICLETA("bicicleta", "Bicicleta", "BICYCLE"),
  COLETIVO("coletivo", "Ônibus", "TRANSIT"),
  BRT("brt", "BRT", "TRANSIT"),
  METRO("metro", "Metrô / VLT", "TRANSIT"),
  APLICATIVO("aplicativo", "App (carro)", "DRIVE"),
  ELETRICO("eletrico", "Carro elétrico", "DRIVE"),
  CARRO("carro", "Carro", "DRIVE");

  private final String codigo;
  private final String rotulo;
  private final String modoGoogle;

  Modal(String codigo, String rotulo, String modoGoogle) {
    this.codigo = codigo;
    this.rotulo = rotulo;
    this.modoGoogle = modoGoogle;
  }

  @JsonValue
  public String getCodigo() {
    return codigo;
  }

  public String getRotulo() {
    return rotulo;
  }

  public String getModoGoogle() {
    return modoGoogle;
  }

  public boolean ehAtivo() {
    return this == PE || this == BICICLETA;
  }

  public boolean ehTransitoPublico() {
    return this == COLETIVO || this == BRT || this == METRO;
  }

  public boolean ehMotor() {
    return this == CARRO || this == APLICATIVO || this == ELETRICO;
  }

  /** Carro a combustão usado como baseline de CO₂ evitado no painel. */
  public boolean ehBaselineCombustao() {
    return this == CARRO;
  }

  @JsonCreator
  public static Modal from(String valor) {
    if (valor == null) {
      return null;
    }
    for (Modal modal : values()) {
      if (modal.codigo.equals(valor) || modal.name().equalsIgnoreCase(valor)) {
        return modal;
      }
    }
    throw new IllegalArgumentException("Modal inválido.");
  }
}
