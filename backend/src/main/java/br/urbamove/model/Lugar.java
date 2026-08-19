package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Lugar(
    String id,
    String nome,
    String bairro,
    String cidade,
    double lat,
    double lng,
    Boolean metro,
    Boolean ciclovia
) {
  public boolean valido() {
    return nome != null && !nome.isBlank() && Double.isFinite(lat) && Double.isFinite(lng);
  }

  public Lugar normalizado() {
    String identificador = (id == null || id.isBlank())
        ? String.format("%.5f,%.5f", lat, lng)
        : id;
    return new Lugar(
        identificador,
        nome.trim(),
        bairro == null ? "" : bairro,
        cidade == null ? "" : cidade,
        lat,
        lng,
        metro,
        ciclovia
    );
  }

  public boolean mesmoPonto(Lugar outro) {
    return outro != null && lat == outro.lat && lng == outro.lng;
  }
}
