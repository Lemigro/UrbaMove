package br.urbamove.model;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PedidoRotas(
    Lugar origem,
    Lugar destino,
    Boolean sustentavelPrimeiro,
    String horario,
    String clima,
    String preferencia
) {

  public String horarioOuPadrao() {
    String valor = normalizar(horario);
    if (valor.equals("tarde") || valor.equals("rush") || valor.equals("pico")
        || valor.equals("noite") || valor.equals("manha")) {
      if (valor.equals("pico") || valor.equals("rush")) {
        return "tarde";
      }
      return valor;
    }
    return "manha";
  }

  public String climaOuPadrao() {
    String valor = normalizar(clima);
    if (valor.equals("chuva") || valor.equals("calor") || valor.equals("seco")) {
      return valor;
    }
    return "seco";
  }

  public String preferenciaOuPadrao() {
    String valor = normalizar(preferencia);
    if (valor.equals("rapido") || valor.equals("barato") || valor.equals("sustentavel")) {
      return valor;
    }
    if (Boolean.FALSE.equals(sustentavelPrimeiro)) {
      return "rapido";
    }
    return "sustentavel";
  }

  private static String normalizar(String valor) {
    if (valor == null || valor.isBlank()) {
      return "";
    }
    return valor.trim().toLowerCase(Locale.ROOT)
        .replace("ã", "a")
        .replace("á", "a")
        .replace("â", "a");
  }
}
