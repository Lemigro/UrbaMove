package br.urbamove.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import br.urbamove.grafo.BuscaCaminho;
import br.urbamove.grafo.BuscaMultimodal;
import br.urbamove.grafo.GrafoCorredorSePiedade;
import br.urbamove.grafo.NoGrafo;
import br.urbamove.grafo.ResultadoBusca;
import br.urbamove.model.Corredor;
import br.urbamove.model.Lugar;
import br.urbamove.model.Modal;
import br.urbamove.model.PontoMapa;

@Service
public class CorredorService {

  private final GrafoCorredorSePiedade grafo = new GrafoCorredorSePiedade();

  public GrafoCorredorSePiedade grafo() {
    return grafo;
  }

  public Corredor descricao() {
    List<PontoMapa> ancoras = new ArrayList<>();
    for (NoGrafo no : grafo.nos()) {
      ancoras.add(new PontoMapa(no.nome(), no.lat(), no.lng()));
    }
    return new Corredor(
        "se-piedade",
        "Alto da Sé (Olinda) → Igreja da Piedade",
        "Corredor acadêmico para análise de Dijkstra/A* (APCA). "
            + "O grafo tem espinha litorânea e interior com cruzamentos.",
        grafo.lugarSe(),
        grafo.lugarPiedade(),
        GrafoCorredorSePiedade.BBOX,
        grafo.quantidadeNos(),
        grafo.quantidadeArestas(),
        "dijkstra",
        List.copyOf(ancoras)
    );
  }

  public boolean noCorredor(Lugar lugar) {
    return lugar != null && grafo.dentroDoCorredor(lugar.lat(), lugar.lng());
  }

  public NoGrafo snap(Lugar lugar) {
    if (lugar == null) {
      return null;
    }
    return grafo.snap(lugar.lat(), lugar.lng());
  }

  /** Dijkstra (rota exibida) + A* (métrica de expansão para a cadeira). */
  public ParBusca caminhosComparados(Modal modal, Lugar origem, Lugar destino) {
    NoGrafo de = snap(origem);
    NoGrafo para = snap(destino);
    if (de == null || para == null) {
      return null;
    }
    ResultadoBusca dijkstra = BuscaCaminho.dijkstra(grafo, de.id(), para.id(), modal);
    ResultadoBusca astar = BuscaCaminho.aEstrela(grafo, de.id(), para.id(), modal);
    return new ParBusca(dijkstra, astar, de, para);
  }

  /** A pé + ônibus com baldeações; null se origem e destino não encaixam em vértices distintos. */
  public BuscaMultimodal.Resultado caminhoMultimodal(Lugar origem, Lugar destino) {
    NoGrafo de = snap(origem);
    NoGrafo para = snap(destino);
    if (de == null || para == null || de.id().equals(para.id())) {
      return null;
    }
    BuscaMultimodal.Resultado resultado = BuscaMultimodal.dijkstra(grafo, de.id(), para.id());
    return resultado.encontrado() ? resultado : null;
  }

  /** Metrô com integração (SEI): a pé ou ônibus até a estação, metrô e saída; null fora do corredor. */
  public BuscaMultimodal.Resultado caminhoIntegrado(Lugar origem, Lugar destino) {
    NoGrafo de = snap(origem);
    NoGrafo para = snap(destino);
    if (de == null || para == null || de.id().equals(para.id())) {
      return null;
    }
    BuscaMultimodal.Resultado resultado = BuscaMultimodal.dijkstraIntegrado(grafo, de.id(), para.id());
    return resultado.encontrado() ? resultado : null;
  }

  public record ParBusca(
      ResultadoBusca dijkstra,
      ResultadoBusca astar,
      NoGrafo origemSnap,
      NoGrafo destinoSnap
  ) {}
}
