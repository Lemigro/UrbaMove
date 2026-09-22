package br.urbamove.service;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class RiscoMapaService {

  private static final String RECURSO = "/mapas/risco-viario-camada.geojson";

  private final JsonNode camada;

  public RiscoMapaService(ObjectMapper mapper) {
    try (InputStream entrada = RiscoMapaService.class.getResourceAsStream(RECURSO)) {
      if (entrada == null) {
        throw new IOException("Recurso ausente: " + RECURSO);
      }
      this.camada = mapper.readTree(entrada);
    } catch (IOException erro) {
      throw new IllegalStateException("Não foi possível ler a camada de risco viário.", erro);
    }
  }

  public JsonNode camada() {
    return camada;
  }
}
