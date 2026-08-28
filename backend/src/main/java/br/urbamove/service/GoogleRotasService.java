package br.urbamove.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.model.Lugar;
import br.urbamove.model.Modal;
import br.urbamove.model.TrechoGoogle;

@Service
public class GoogleRotasService {

  private static final Logger log = LoggerFactory.getLogger(GoogleRotasService.class);
  private static final String URL = "https://routes.googleapis.com/directions/v2:computeRoutes";
  private static final String FIELD_MASK =
      "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline";

  private final RestClient restClient;
  private final UrbamoveProperties propriedades;
  private final Map<String, TrechoGoogle> cache = new ConcurrentHashMap<>();

  public GoogleRotasService(RestClient restClient, UrbamoveProperties propriedades) {
    this.restClient = restClient;
    this.propriedades = propriedades;
  }

  public TrechoGoogle pedir(Modal modal, Lugar origem, Lugar destino) {
    String chave = propriedades.getGoogleApiKey();
    if (chave.isBlank()) {
      return null;
    }

    String idCache = chaveCache(modal) + ":" + origem.lat() + "," + origem.lng()
        + ":" + destino.lat() + "," + destino.lng();
    TrechoGoogle lembrado = cache.get(idCache);
    if (lembrado != null) {
      return lembrado;
    }

    Map<String, Object> corpo = new LinkedHashMap<>();
    corpo.put("origin", ponto(origem));
    corpo.put("destination", ponto(destino));
    corpo.put("travelMode", modal.getModoGoogle());
    corpo.put("languageCode", "pt-BR");
    corpo.put("units", "METRIC");
    if (modal.ehMotor()) {
      corpo.put("routingPreference", "TRAFFIC_UNAWARE");
    }

    try {
      RespostaRoutes json = restClient.post()
          .uri(URL)
          .contentType(MediaType.APPLICATION_JSON)
          .header("X-Goog-Api-Key", chave)
          .header("X-Goog-FieldMask", FIELD_MASK)
          .body(corpo)
          .exchange((pedido, resposta) -> {
            RespostaRoutes lido = resposta.bodyTo(RespostaRoutes.class);
            if (resposta.getStatusCode().isError()) {
              String mensagem = lido != null && lido.error() != null && lido.error().message() != null
                  ? lido.error().message()
                  : String.valueOf(resposta.getStatusCode().value());
              log.warn("Google Routes ({}): {}", modal.getCodigo(), mensagem);
              return null;
            }
            return lido;
          });

      if (json == null || json.routes() == null || json.routes().isEmpty()) {
        return null;
      }
      RotaGoogle rota = json.routes().get(0);
      String encoded = rota.polyline() == null ? null : rota.polyline().encodedPolyline();
      Integer metros = rota.distanceMeters();
      if (encoded == null || encoded.isBlank() || metros == null) {
        return null;
      }

      int segundos = parseSegundos(rota.duration());
      TrechoGoogle trecho = new TrechoGoogle(
          Geografia.arredondar1(metros / 1000.0),
          Math.max(1, Math.round(segundos / 60.0f)),
          decodificarPolyline(encoded)
      );
      cache.put(idCache, trecho);
      return trecho;
    } catch (RestClientException erro) {
      log.warn("Google Routes ({}): {}", modal.getCodigo(), erro.toString());
      return null;
    }
  }

  static List<double[]> decodificarPolyline(String encoded) {
    List<double[]> pontos = new ArrayList<>();
    int indice = 0;
    int lat = 0;
    int lng = 0;

    while (indice < encoded.length()) {
      int resultado = 0;
      int deslocamento = 0;
      int b;
      do {
        b = encoded.charAt(indice++) - 63;
        resultado |= (b & 31) << deslocamento;
        deslocamento += 5;
      } while (b >= 32);
      lat += ((resultado & 1) != 0) ? ~(resultado >> 1) : (resultado >> 1);

      resultado = 0;
      deslocamento = 0;
      do {
        b = encoded.charAt(indice++) - 63;
        resultado |= (b & 31) << deslocamento;
        deslocamento += 5;
      } while (b >= 32);
      lng += ((resultado & 1) != 0) ? ~(resultado >> 1) : (resultado >> 1);

      pontos.add(new double[] {lat / 1e5, lng / 1e5});
    }
    return pontos;
  }

  private static int parseSegundos(String duration) {
    if (duration == null || duration.isBlank()) {
      return 0;
    }
    try {
      return Integer.parseInt(duration.replaceAll("s$", ""));
    } catch (NumberFormatException erro) {
      return 0;
    }
  }

  private static Map<String, Object> ponto(Lugar lugar) {
    return Map.of(
        "location",
        Map.of("latLng", Map.of("latitude", lugar.lat(), "longitude", lugar.lng()))
    );
  }

  /** Carro, app e elétrico compartilham o mesmo pedido DRIVE no Google. */
  private static String chaveCache(Modal modal) {
    return modal.ehMotor() ? "DRIVE" : modal.getCodigo();
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record RespostaRoutes(List<RotaGoogle> routes, ErroGoogle error) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record RotaGoogle(Integer distanceMeters, String duration, PolylineGoogle polyline) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record PolylineGoogle(String encodedPolyline) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record ErroGoogle(String message) {}
}
