package br.urbamove.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.urbamove.model.Lugar;
import br.urbamove.model.PedidoRotas;
import br.urbamove.model.RespostaRotas;
import br.urbamove.model.RotaComparada;
import br.urbamove.service.ComparadorService;

@RestController
@RequestMapping("/api")
public class RotasController {

  private final ComparadorService comparador;

  public RotasController(ComparadorService comparador) {
    this.comparador = comparador;
  }

  @PostMapping("/rotas")
  public RespostaRotas rotas(@RequestBody PedidoRotas pedido) {
    Lugar origem = pedido == null ? null : pedido.origem();
    Lugar destino = pedido == null ? null : pedido.destino();
    if (origem == null || destino == null || !origem.valido() || !destino.valido()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe origem e destino válidos.");
    }
    origem = origem.normalizado();
    destino = destino.normalizado();
    if (origem.mesmoPonto(destino)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Escolha origem e destino diferentes.");
    }

    String horario = pedido.horarioOuPadrao();
    String clima = pedido.climaOuPadrao();
    String preferencia = pedido.preferenciaOuPadrao();

    List<RotaComparada> lista = comparador.comparar(origem, destino, horario, clima);
    lista = comparador.ordenar(lista, preferencia, clima);
    return new RespostaRotas(origem, destino, lista);
  }
}
