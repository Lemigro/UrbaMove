package br.urbamove.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.JsonNode;

import br.urbamove.service.RiscoMapaService;

@RestController
@RequestMapping("/api")
public class RiscoMapaController {

  private final RiscoMapaService riscoMapa;

  public RiscoMapaController(RiscoMapaService riscoMapa) {
    this.riscoMapa = riscoMapa;
  }

  /** GeoJSON dos bairros de Recife coloridos pelo histórico de sinistros (ODS 3.6). */
  @GetMapping("/risco-mapa")
  public JsonNode riscoMapa() {
    return riscoMapa.camada();
  }
}
