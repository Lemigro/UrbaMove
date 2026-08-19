package br.urbamove.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.urbamove.model.CamadaMapa;
import br.urbamove.model.PontoMapa;

@Service
public class CamadasOsmService {

  private final List<CamadaMapa> camadas;

  public CamadasOsmService(ObjectMapper mapper) {
    try {
      this.camadas = List.of(
          ler(
              mapper,
              "/mapas/ciclovias.geojson",
              "ciclovias-osm",
              "bicicleta",
              "Ciclovias",
              "Malha cicloviária em Recife, Olinda e Jaboatão dos Guararapes."
          ),
          ler(
              mapper,
              "/mapas/metro.geojson",
              "metro-osm",
              "metro",
              "Metrô e VLT",
              "Estações e eixos da Região Metropolitana."
          ),
          ler(
              mapper,
              "/mapas/onibus.geojson",
              "onibus-osm",
              "onibus",
              "Pontos de ônibus",
              "Paradas identificadas na malha urbana da região."
          )
      );
    } catch (IOException erro) {
      throw new IllegalStateException("Não foi possível ler as camadas GeoJSON do OpenStreetMap.", erro);
    }
  }

  public List<CamadaMapa> listar() {
    return camadas;
  }

  private static CamadaMapa ler(
      ObjectMapper mapper,
      String recurso,
      String id,
      String tipo,
      String nome,
      String detalheBase
  ) throws IOException {
    try (InputStream entrada = CamadasOsmService.class.getResourceAsStream(recurso)) {
      if (entrada == null) {
        throw new IOException("Recurso ausente: " + recurso);
      }
      JsonNode raiz = mapper.readTree(entrada);
      List<List<double[]>> trajetos = new ArrayList<>();
      List<PontoMapa> pontos = new ArrayList<>();
      JsonNode features = raiz.path("features");
      if (features.isArray()) {
        for (JsonNode feature : features) {
          JsonNode geometria = feature.path("geometry");
          String tipoGeom = geometria.path("type").asText("");
          String rotulo = feature.path("properties").path("nome").asText("Ponto");
          if ("Point".equals(tipoGeom)) {
            JsonNode coords = geometria.path("coordinates");
            if (coords.size() >= 2) {
              double lng = coords.get(0).asDouble();
              double lat = coords.get(1).asDouble();
              pontos.add(new PontoMapa(rotulo, lat, lng));
            }
          } else if ("LineString".equals(tipoGeom)) {
            List<double[]> linha = linha(geometria.path("coordinates"));
            if (linha.size() >= 2) {
              trajetos.add(linha);
            }
          } else if ("MultiLineString".equals(tipoGeom)) {
            for (JsonNode parte : geometria.path("coordinates")) {
              List<double[]> linha = linha(parte);
              if (linha.size() >= 2) {
                trajetos.add(linha);
              }
            }
          }
        }
      }
      String detalhe = resumo(trajetos.size(), pontos.size(), detalheBase);
      return new CamadaMapa(id, tipo, nome, detalhe, trajetos, pontos);
    }
  }

  private static List<double[]> linha(JsonNode coordenadas) {
    List<double[]> pontos = new ArrayList<>();
    if (!coordenadas.isArray()) {
      return pontos;
    }
    for (JsonNode par : coordenadas) {
      if (par.size() >= 2) {
        pontos.add(new double[] { par.get(1).asDouble(), par.get(0).asDouble() });
      }
    }
    return pontos;
  }

  private static String resumo(int linhas, int pontos, String detalheBase) {
    List<String> partes = new ArrayList<>();
    if (linhas > 0) {
      partes.add(linhas + (linhas == 1 ? " trecho" : " trechos"));
    }
    if (pontos > 0) {
      partes.add(pontos + (pontos == 1 ? " ponto" : " pontos"));
    }
    if (partes.isEmpty()) {
      return detalheBase;
    }
    return String.join(", ", partes) + ". " + detalheBase;
  }
}
