package br.urbamove.grafo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

import br.urbamove.model.Modal;
import br.urbamove.service.CatalogoService;
import br.urbamove.service.Geografia;

/**
 * Caminho a pé + ônibus em grafo em camadas: cada estado é (vértice, camada) e as
 * baldeações são arcos entre camadas no mesmo vértice. O ônibus é usado ao menos uma vez.
 */
public final class BuscaMultimodal {

  public static final double ESPERA_ONIBUS_MIN = 8;

  public enum Camada {
    A_PE_ANTES,
    ONIBUS,
    A_PE_DEPOIS
  }

  public record Estado(String no, Camada camada) {}

  public record Resultado(
      List<Estado> estados,
      double custo,
      double minutos,
      double km,
      int estadosExpandidos
  ) {
    public boolean encontrado() {
      return !estados.isEmpty();
    }

    public List<String> embarques() {
      return trocas(Camada.ONIBUS);
    }

    public List<String> desembarques() {
      return trocas(Camada.A_PE_DEPOIS);
    }

    private List<String> trocas(Camada destino) {
      List<String> nos = new ArrayList<>();
      for (int i = 1; i < estados.size(); i++) {
        if (estados.get(i).camada() == destino && estados.get(i - 1).camada() != destino) {
          nos.add(estados.get(i).no());
        }
      }
      return nos;
    }
  }

  private record Arco(Estado para, double custo, double minutos, double km) {}

  private record Fronteira(Estado estado, double f) {}

  private BuscaMultimodal() {}

  public static Resultado dijkstra(GrafoCorredorSePiedade grafo, String origem, String destino) {
    return buscar(grafo, origem, destino, false);
  }

  public static Resultado aEstrela(GrafoCorredorSePiedade grafo, String origem, String destino) {
    return buscar(grafo, origem, destino, true);
  }

  private static Resultado buscar(GrafoCorredorSePiedade grafo, String origem, String destino, boolean heuristica) {
    Estado inicio = new Estado(origem, Camada.A_PE_ANTES);
    Estado fim = new Estado(destino, Camada.A_PE_DEPOIS);
    Map<Estado, Double> custo = new HashMap<>();
    Map<Estado, Estado> anterior = new HashMap<>();
    Map<Estado, Arco> chegada = new HashMap<>();
    Set<Estado> fechados = new HashSet<>();
    PriorityQueue<Fronteira> abertos = new PriorityQueue<>(Comparator.comparingDouble(Fronteira::f));
    custo.put(inicio, 0.0);
    abertos.add(new Fronteira(inicio, 0));

    int expandidos = 0;
    while (!abertos.isEmpty()) {
      Estado atual = abertos.poll().estado();
      if (!fechados.add(atual)) {
        continue;
      }
      expandidos++;
      if (atual.equals(fim)) {
        break;
      }
      for (Arco arco : arcos(grafo, atual)) {
        if (fechados.contains(arco.para())) {
          continue;
        }
        double candidato = custo.get(atual) + arco.custo();
        if (candidato < custo.getOrDefault(arco.para(), Double.POSITIVE_INFINITY)) {
          custo.put(arco.para(), candidato);
          anterior.put(arco.para(), atual);
          chegada.put(arco.para(), arco);
          double h = heuristica ? estimativa(grafo, arco.para().no(), destino) : 0;
          abertos.add(new Fronteira(arco.para(), candidato + h));
        }
      }
    }

    if (!anterior.containsKey(fim)) {
      return new Resultado(List.of(), Double.NaN, Double.NaN, Double.NaN, expandidos);
    }
    List<Estado> estados = new ArrayList<>();
    double minutos = 0;
    double km = 0;
    for (Estado e = fim; e != null; e = anterior.get(e)) {
      estados.add(e);
      Arco arco = chegada.get(e);
      if (arco != null) {
        minutos += arco.minutos();
        km += arco.km();
      }
    }
    Collections.reverse(estados);
    return new Resultado(estados, custo.get(fim), minutos, Geografia.arredondar1(km), expandidos);
  }

  private static List<Arco> arcos(GrafoCorredorSePiedade grafo, Estado estado) {
    Modal modal = estado.camada() == Camada.ONIBUS ? Modal.COLETIVO : Modal.PE;
    List<Arco> arcos = new ArrayList<>();
    for (GrafoCorredorSePiedade.Vizinho viz : grafo.vizinhos(estado.no())) {
      double porKm = 60 / CatalogoService.velocidadePadraoKmh(modal);
      arcos.add(new Arco(
          new Estado(viz.id(), estado.camada()),
          BuscaCaminho.pesoAresta(viz, modal) * porKm,
          viz.km() * porKm,
          viz.km()));
    }
    // Baldeação: caminhada entre o vértice e a parada mais próxima, mais a espera no embarque.
    double acesso = grafo.metrosAteParada(estado.no()) / 1000
        * 60 / CatalogoService.velocidadePadraoKmh(Modal.PE);
    if (estado.camada() == Camada.ONIBUS) {
      arcos.add(new Arco(new Estado(estado.no(), Camada.A_PE_DEPOIS), acesso, acesso, 0));
    } else {
      double embarque = acesso + ESPERA_ONIBUS_MIN;
      arcos.add(new Arco(new Estado(estado.no(), Camada.ONIBUS), embarque, embarque, 0));
    }
    return arcos;
  }

  /** Tempo em linha reta na maior velocidade da rede: nunca superestima o custo restante. */
  private static double estimativa(GrafoCorredorSePiedade grafo, String de, String para) {
    double km = Geografia.distanciaHaversineKm(grafo.no(de).coordenada(), grafo.no(para).coordenada());
    return km * 60 / CatalogoService.velocidadePadraoKmh(Modal.COLETIVO);
  }
}
