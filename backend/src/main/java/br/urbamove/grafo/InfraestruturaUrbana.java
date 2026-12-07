package br.urbamove.grafo;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.urbamove.service.Geografia;

/** Distância até paradas de ônibus e ciclovias do OpenStreetMap (base do indicador ODS 9). */
final class InfraestruturaUrbana {

  private static final double ALCANCE_METROS = 1000;
  private static final List<double[]> PARADAS = ler("/mapas/onibus.geojson");
  private static final List<double[]> CICLOVIAS = ler("/mapas/ciclovias.geojson");

  private InfraestruturaUrbana() {}

  static double metrosAteParada(double[] ponto) {
    return metrosAteMaisProximo(ponto, PARADAS);
  }

  static double metrosAteCiclovia(double[] ponto) {
    return metrosAteMaisProximo(ponto, CICLOVIAS);
  }

  /** 0 = infraestrutura ao lado; 1 = a 1 km ou mais. */
  static double deficit(double metros) {
    return Math.min(1, metros / ALCANCE_METROS);
  }

  private static double metrosAteMaisProximo(double[] ponto, List<double[]> referencias) {
    double menor = Double.POSITIVE_INFINITY;
    for (double[] referencia : referencias) {
      menor = Math.min(menor, Geografia.distanciaHaversineKm(ponto, referencia) * 1000);
    }
    return menor;
  }

  private static List<double[]> ler(String recurso) {
    try (InputStream entrada = InfraestruturaUrbana.class.getResourceAsStream(recurso)) {
      if (entrada == null) {
        throw new IOException("Recurso ausente: " + recurso);
      }
      List<double[]> pontos = new ArrayList<>();
      for (JsonNode feature : new ObjectMapper().readTree(entrada).path("features")) {
        JsonNode geometria = feature.path("geometry");
        JsonNode coordenadas = geometria.path("coordinates");
        if ("Point".equals(geometria.path("type").asText())) {
          pontos.add(new double[] {coordenadas.get(1).asDouble(), coordenadas.get(0).asDouble()});
        } else if ("LineString".equals(geometria.path("type").asText())) {
          for (JsonNode par : coordenadas) {
            pontos.add(new double[] {par.get(1).asDouble(), par.get(0).asDouble()});
          }
        }
      }
      return List.copyOf(pontos);
    } catch (IOException erro) {
      throw new IllegalStateException("Não foi possível ler " + recurso, erro);
    }
  }
}
