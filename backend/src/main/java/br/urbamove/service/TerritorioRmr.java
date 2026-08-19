package br.urbamove.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

final class TerritorioRmr {

  static final List<String> MUNICIPIOS = List.of("Recife", "Olinda", "Jaboatão dos Guararapes");

  /** Nominatim: minLon,minLat,maxLon,maxLat */
  static final String VIEWBOX = "-35.12,-8.24,-34.80,-7.94";

  private TerritorioRmr() {}

  static String identificar(String... partes) {
    String jaboatao = null;
    String olinda = null;
    String recife = null;
    for (String parte : partes) {
      if (parte == null || parte.isBlank()) {
        continue;
      }
      for (String token : parte.split("[,/|]")) {
        String n = normalizar(token);
        if (n.contains("jaboatao")) {
          jaboatao = "Jaboatão dos Guararapes";
        } else if (n.equals("olinda")) {
          olinda = "Olinda";
        } else if (n.equals("recife")) {
          recife = "Recife";
        }
      }
    }
    if (jaboatao != null) {
      return jaboatao;
    }
    if (olinda != null) {
      return olinda;
    }
    return recife;
  }

  private static String normalizar(String texto) {
    String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "");
    return semAcento.toLowerCase(Locale.ROOT).trim();
  }
}
