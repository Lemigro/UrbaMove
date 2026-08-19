package br.urbamove.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.model.Catalogo;
import br.urbamove.model.RespostaSaude;
import br.urbamove.service.CatalogoService;

@RestController
@RequestMapping("/api")
public class CatalogoController {

  private final CatalogoService catalogo;
  private final UrbamoveProperties propriedades;

  public CatalogoController(CatalogoService catalogo, UrbamoveProperties propriedades) {
    this.catalogo = catalogo;
    this.propriedades = propriedades;
  }

  @GetMapping("/saude")
  public RespostaSaude saude() {
    return new RespostaSaude(true, "UrbaMove", CatalogoService.CIDADE.nome(), propriedades.googleHabilitado());
  }

  @GetMapping("/catalogo")
  public Catalogo catalogo() {
    return catalogo.obter();
  }
}
