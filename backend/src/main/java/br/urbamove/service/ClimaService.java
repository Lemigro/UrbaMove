package br.urbamove.service;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import br.urbamove.controller.ApiException;
import br.urbamove.model.RespostaClima;

@Service
public class ClimaService {

  private static final double LAT_PADRAO = -8.05;
  private static final double LNG_PADRAO = -34.88;

  private final RestClient restClient;

  public ClimaService(RestClient restClient) {
    this.restClient = restClient;
  }

  public RespostaClima atual(Double lat, Double lng) {
    double latitude = lat != null && Double.isFinite(lat) ? lat : LAT_PADRAO;
    double longitude = lng != null && Double.isFinite(lng) ? lng : LNG_PADRAO;

    var uri = UriComponentsBuilder
        .fromUriString("https://api.open-meteo.com/v1/forecast")
        .queryParam("latitude", latitude)
        .queryParam("longitude", longitude)
        .queryParam("current", "temperature_2m,precipitation,weather_code")
        .queryParam("timezone", "America/Recife")
        .build()
        .toUri();

    try {
      RespostaOpenMeteo json = restClient.get()
          .uri(uri)
          .retrieve()
          .onStatus(status -> status.isError(), (pedido, resposta) -> {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível obter o clima atual.");
          })
          .body(RespostaOpenMeteo.class);

      if (json == null || json.current() == null) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "Resposta de clima vazia.");
      }

      double temp = json.current().temperature_2m() == null ? 28.0 : json.current().temperature_2m();
      double chuva = json.current().precipitation() == null ? 0.0 : json.current().precipitation();
      int codigo = json.current().weather_code() == null ? 0 : json.current().weather_code();
      String clima = classificar(temp, chuva, codigo);
      return new RespostaClima(clima, temp, chuva, codigo, descricao(clima, temp, chuva));
    } catch (ApiException erro) {
      throw erro;
    } catch (RestClientException erro) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível obter o clima atual.");
    }
  }

  static String classificar(double temperaturaC, double precipitacaoMm, int codigoTempo) {
    boolean chuvaCodigo = codigoTempo == 51 || codigoTempo == 53 || codigoTempo == 55
        || codigoTempo == 61 || codigoTempo == 63 || codigoTempo == 65
        || codigoTempo == 66 || codigoTempo == 67
        || codigoTempo == 80 || codigoTempo == 81 || codigoTempo == 82
        || codigoTempo == 95 || codigoTempo == 96 || codigoTempo == 99;
    if (precipitacaoMm >= 0.2 || chuvaCodigo) {
      return "chuva";
    }
    if (temperaturaC >= 32.0) {
      return "calor";
    }
    return "seco";
  }

  private static String descricao(String clima, double temp, double chuva) {
    return switch (clima) {
      case "chuva" -> String.format("Chuva (%.1f mm) · %.0f °C — Open-Meteo", chuva, temp);
      case "calor" -> String.format("Calor (%.0f °C) — Open-Meteo", temp);
      default -> String.format("Seco / ameno (%.0f °C) — Open-Meteo", temp);
    };
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record RespostaOpenMeteo(Atual current) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record Atual(Double temperature_2m, Double precipitation, Integer weather_code) {}
}
