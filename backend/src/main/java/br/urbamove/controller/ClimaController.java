package br.urbamove.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.urbamove.model.RespostaClima;
import br.urbamove.service.ClimaService;

@RestController
@RequestMapping("/api")
public class ClimaController {

  private final ClimaService clima;

  public ClimaController(ClimaService clima) {
    this.clima = clima;
  }

  @GetMapping("/clima")
  public RespostaClima clima(
      @RequestParam(required = false) Double lat,
      @RequestParam(required = false) Double lng
  ) {
    return clima.atual(lat, lng);
  }
}
