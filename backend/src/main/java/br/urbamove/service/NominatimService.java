package br.urbamove.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import br.urbamove.controller.ApiException;
import br.urbamove.grafo.GrafoCorredorSePiedade;
import br.urbamove.grafo.NoGrafo;
import br.urbamove.model.Lugar;

@Service
public class NominatimService {

  private static final String USER_AGENT = "UrbaMove/1.0 (projeto academico de mobilidade urbana)";
  private static final ParameterizedTypeReference<List<ResultadoNominatim>> LISTA =
      new ParameterizedTypeReference<>() {};

  private final RestClient restClient;
  private final CorredorService corredor;

  public NominatimService(RestClient restClient, CorredorService corredor) {
    this.restClient = restClient;
    this.corredor = corredor;
  }

  public List<Lugar> buscar(String consulta) {
    String termo = consulta == null ? "" : consulta.trim();
    if (termo.length() < 3) {
      return List.of();
    }

    Map<String, Lugar> porId = new LinkedHashMap<>();
    for (Lugar local : buscarNosDoGrafo(termo)) {
      porId.put(local.id(), local);
    }

    try {
      for (Lugar lugar : buscarNominatim(termo, true)) {
        porId.putIfAbsent(localChave(lugar), lugar);
      }
      if (porId.size() < 2) {
        for (Lugar lugar : buscarNominatim(termo, false)) {
          if (!corredor.grafo().dentroDoCorredor(lugar.lat(), lugar.lng())) {
            continue;
          }
          porId.putIfAbsent(localChave(lugar), lugar);
        }
      }
    } catch (ApiException erro) {
      if (porId.isEmpty()) {
        throw erro;
      }
    }

    return porId.values().stream().limit(8).toList();
  }

  private List<Lugar> buscarNosDoGrafo(String termo) {
    String alvo = normalizar(termo);
    List<Lugar> achados = new ArrayList<>();
    GrafoCorredorSePiedade grafo = corredor.grafo();
    for (NoGrafo no : grafo.nos()) {
      if (!nomeDoNoCombina(alvo, no)) {
        continue;
      }
      String cidade = no.lat() < -8.16 ? "Jaboatão dos Guararapes" : "Recife";
      achados.add(new Lugar(no.id(), no.nome(), no.nome(), cidade, no.lat(), no.lng(), null, null));
    }
    return achados;
  }

  private static boolean nomeDoNoCombina(String alvo, NoGrafo no) {
    String nome = normalizar(no.nome());
    if (nome.contains(alvo) || alvo.contains(nome)) {
      return true;
    }
    for (String pedaco : nome.split("[/\\\\-]+|\\s+")) {
      if (pedaco.length() >= 3 && (alvo.contains(pedaco) || pedaco.contains(alvo))) {
        return true;
      }
    }
    return (alvo.equals("se") || alvo.contains("catedral") || alvo.contains("marco zero"))
        && no.id().equals(GrafoCorredorSePiedade.ID_SE);
  }

  private List<Lugar> buscarNominatim(String termo, boolean bounded) {
    var uri = UriComponentsBuilder.fromUriString("https://nominatim.openstreetmap.org/search")
        .queryParam("q", termo)
        .queryParam("format", "json")
        .queryParam("addressdetails", "1")
        .queryParam("limit", "12")
        .queryParam("countrycodes", "br")
        .queryParam("viewbox", GrafoCorredorSePiedade.VIEWBOX)
        .queryParam("bounded", bounded ? "1" : "0")
        .build()
        .encode()
        .toUri();

    try {
      List<ResultadoNominatim> lista = restClient.get()
          .uri(uri)
          .header("User-Agent", USER_AGENT)
          .header("Accept", "application/json")
          .header("Accept-Language", "pt-BR")
          .retrieve()
          .onStatus(status -> status.isError(), (pedido, resposta) -> {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível buscar o endereço.");
          })
          .body(LISTA);
      if (lista == null) {
        return List.of();
      }
      return lista.stream()
          .map(this::paraLugar)
          .filter(lugar -> corredor.grafo().dentroDoCorredor(lugar.lat(), lugar.lng()))
          .toList();
    } catch (ApiException erro) {
      throw erro;
    } catch (RestClientException erro) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível buscar o endereço.");
    }
  }

  public Lugar reverso(double lat, double lng) {
    var uri = UriComponentsBuilder.fromUriString("https://nominatim.openstreetmap.org/reverse")
        .queryParam("lat", lat)
        .queryParam("lon", lng)
        .queryParam("format", "json")
        .queryParam("addressdetails", "1")
        .build()
        .encode()
        .toUri();

    try {
      ResultadoNominatim item = restClient.get()
          .uri(uri)
          .header("User-Agent", USER_AGENT)
          .header("Accept", "application/json")
          .header("Accept-Language", "pt-BR")
          .retrieve()
          .onStatus(status -> status.isError(), (pedido, resposta) -> {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível identificar o ponto no mapa.");
          })
          .body(ResultadoNominatim.class);
      if (item == null) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível identificar o ponto no mapa.");
      }
      Lugar lugar = paraLugar(new ResultadoNominatim(
          item.placeId() == 0 ? System.currentTimeMillis() : item.placeId(),
          item.displayName(),
          String.valueOf(lat),
          String.valueOf(lng),
          item.address()
      ));
      return new Lugar(
          "mapa-%.5f-%.5f".formatted(lat, lng),
          lugar.nome(),
          lugar.bairro(),
          lugar.cidade(),
          lat,
          lng,
          lugar.metro(),
          lugar.ciclovia()
      );
    } catch (ApiException erro) {
      throw erro;
    } catch (RestClientException erro) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível identificar o ponto no mapa.");
    }
  }

  private static String localChave(Lugar lugar) {
    return "%.5f:%.5f".formatted(lugar.lat(), lugar.lng());
  }

  private static String normalizar(String texto) {
    String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replaceAll("\\p{M}+", "");
    return semAcento.toLowerCase(Locale.ROOT).trim();
  }

  private Lugar paraLugar(ResultadoNominatim item) {
    Endereco endereco = item.address();
    String rua = endereco == null ? null : endereco.road();
    String bairro = "";
    if (endereco != null) {
      if (endereco.suburb() != null) {
        bairro = endereco.suburb();
      } else if (endereco.neighbourhood() != null) {
        bairro = endereco.neighbourhood();
      } else if (endereco.cityDistrict() != null) {
        bairro = endereco.cityDistrict();
      } else if (endereco.city() != null) {
        bairro = endereco.city();
      } else if (endereco.town() != null) {
        bairro = endereco.town();
      }
    }
    String municipio = TerritorioRmr.identificar(
        endereco == null ? null : endereco.city(),
        endereco == null ? null : endereco.town(),
        endereco == null ? null : endereco.municipality(),
        endereco == null ? null : endereco.cityDistrict(),
        item.displayName()
    );
    if (municipio == null || municipio.isBlank()) {
      double lat = Double.parseDouble(item.lat());
      municipio = lat < -8.16 ? "Jaboatão dos Guararapes" : "Recife";
    }
    String nome;
    if (rua != null && !rua.isBlank()) {
      nome = bairro.isBlank() ? rua : rua + " — " + bairro;
    } else {
      String display = item.displayName() == null ? "Ponto no mapa" : item.displayName();
      String[] partes = display.split(",");
      nome = partes.length >= 2 ? partes[0].trim() + "," + partes[1] : display;
    }
    return new Lugar(
        "osm-" + item.placeId(),
        nome,
        bairro,
        municipio,
        Double.parseDouble(item.lat()),
        Double.parseDouble(item.lon()),
        null,
        null
    );
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  private record ResultadoNominatim(
      long placeId,
      String displayName,
      String lat,
      String lon,
      Endereco address
  ) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  private record Endereco(
      String suburb,
      String neighbourhood,
      String cityDistrict,
      String city,
      String town,
      String village,
      String municipality,
      String road
  ) {}
}
