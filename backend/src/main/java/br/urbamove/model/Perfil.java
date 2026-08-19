package br.urbamove.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Perfil(String nome, String email, double metaSemanalKg, List<ViagemSalva> viagens) {

  public Perfil {
    nome = nome == null ? "" : nome;
    email = email == null ? "" : email;
    viagens = viagens == null ? List.of() : viagens;
  }

  public static Perfil vazio() {
    return new Perfil("", "", 4, List.of());
  }
}
