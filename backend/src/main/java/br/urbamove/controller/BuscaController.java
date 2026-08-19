package br.urbamove.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.urbamove.model.RespostaLugares;
import br.urbamove.model.RespostaPonto;
import br.urbamove.service.NominatimService;

@RestController
@RequestMapping("/api")
public class BuscaController {

  private final NominatimService nominatim;

  public BuscaController(NominatimService nominatim) {
    this.nominatim = nominatim;
  }

  @GetMapping("/lugares")
  public RespostaLugares lugares(@RequestParam(name = "q", defaultValue = "") String consulta) {
    return new RespostaLugares(nominatim.buscar(consulta));
  }

  @GetMapping("/ponto")
  public RespostaPonto ponto(@RequestParam double lat, @RequestParam double lng) {
    if (!Double.isFinite(lat) || !Double.isFinite(lng)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe latitude e longitude.");
    }
    return new RespostaPonto(nominatim.reverso(lat, lng));
  }
}
