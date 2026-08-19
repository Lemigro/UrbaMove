package br.urbamove.model;

import java.util.List;

public record RiscoViario(
    String nivel,
    boolean inviavel,
    String resumo,
    List<String> bairros
) {
  public static RiscoViario indisponivel(String motivo) {
    return new RiscoViario("indisponivel", false, motivo, List.of());
  }

  public int pesoOrdenacao() {
    if (inviavel) {
      return 2;
    }
    if ("alto".equals(nivel)) {
      return 1;
    }
    return 0;
  }
}
