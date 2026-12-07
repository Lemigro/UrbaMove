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
import java.util.function.Function;

import br.urbamove.model.Modal;
import br.urbamove.service.CatalogoService;
import br.urbamove.service.Geografia;

/**
 * Caminhos multimodais em grafo em camadas: cada estado é (vértice, camada) e as
 * baldeações são arcos entre camadas no mesmo vértice. Há duas redes:
 * a pé + ônibus, e a integrada (a pé + ônibus + metrô com Terminais Integrados).
 */
public final class BuscaMultimodal {

  public static final double ESPERA_ONIBUS_MIN = 8;
  public static final double ESPERA_METRO_MIN = 15;

  public enum Camada {
    A_PE_ANTES,
    ONIBUS,
    METRO,
    ONIBUS_DEPOIS,
    A_PE_DEPOIS;

    Modal modal() {
      return switch (this) {
        case ONIBUS, ONIBUS_DEPOIS -> Modal.COLETIVO;
        case METRO -> Modal.METRO;
        default -> Modal.PE;
      };
    }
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

    /** Vértices onde se sobe em um veículo (ônibus ou metrô). */
    public List<String> embarques() {
      List<String> nos = new ArrayList<>();
      for (int i = 1; i < estados.size(); i++) {
        Camada agora = estados.get(i).camada();
        if (agora != estados.get(i - 1).camada() && agora.modal() != Modal.PE) {
          nos.add(estados.get(i).no());
        }
      }
      return nos;
    }

    /** Vértices onde se volta a caminhar. */
    public List<String> desembarques() {
      List<String> nos = new ArrayList<>();
      for (int i = 1; i < estados.size(); i++) {
        Camada agora = estados.get(i).camada();
        if (agora != estados.get(i - 1).camada() && agora.modal() == Modal.PE) {
          nos.add(estados.get(i).no());
        }
      }
      return nos;
    }
  }

  record Arco(Estado para, double custo, double minutos, double km) {}

  private record Fronteira(Estado estado, double f) {}

  private BuscaMultimodal() {}

  public static Resultado dijkstra(GrafoCorredorSePiedade grafo, String origem, String destino) {
    return aPeEOnibus(grafo, origem, destino, false);
  }

  public static Resultado aEstrela(GrafoCorredorSePiedade grafo, String origem, String destino) {
    return aPeEOnibus(grafo, origem, destino, true);
  }

  public static Resultado dijkstraIntegrado(GrafoCorredorSePiedade grafo, String origem, String destino) {
    return integrada(grafo, origem, destino, false);
  }

  public static Resultado aEstrelaIntegrado(GrafoCorredorSePiedade grafo, String origem, String destino) {
    return integrada(grafo, origem, destino, true);
  }

  /** Vértice do corredor ou estação de metrô. */
  public static NoGrafo no(GrafoCorredorSePiedade grafo, String id) {
    return grafo.redeMetro().no(id);
  }

  private static Resultado aPeEOnibus(
      GrafoCorredorSePiedade grafo, String origem, String destino, boolean heuristica) {
    return buscar(grafo, origem, destino, estado -> arcosOnibus(grafo, estado),
        heuristica ? Modal.COLETIVO : null);
  }

  private static Resultado integrada(
      GrafoCorredorSePiedade grafo, String origem, String destino, boolean heuristica) {
    return buscar(grafo, origem, destino, estado -> arcosIntegrados(grafo, estado),
        heuristica ? Modal.METRO : null);
  }

  /** maisRapido != null liga a heurística: linha reta percorrida na velocidade desse modal. */
  private static Resultado buscar(
      GrafoCorredorSePiedade grafo,
      String origem,
      String destino,
      Function<Estado, List<Arco>> vizinhanca,
      Modal maisRapido
  ) {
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
      for (Arco arco : vizinhanca.apply(atual)) {
        if (fechados.contains(arco.para())) {
          continue;
        }
        double candidato = custo.get(atual) + arco.custo();
        if (candidato < custo.getOrDefault(arco.para(), Double.POSITIVE_INFINITY)) {
          custo.put(arco.para(), candidato);
          anterior.put(arco.para(), atual);
          chegada.put(arco.para(), arco);
          double h = maisRapido == null ? 0 : estimativa(grafo, arco.para().no(), destino, maisRapido);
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

  private static List<Arco> arcosOnibus(GrafoCorredorSePiedade grafo, Estado estado) {
    List<Arco> arcos = new ArrayList<>();
    deslocamentos(arcos, grafo.vizinhos(estado.no()), estado.camada());
    // Baldeação: caminhada entre o vértice e a parada mais próxima, mais a espera no embarque.
    double acesso = minutosAteParada(grafo, estado.no());
    if (estado.camada() == Camada.ONIBUS) {
      trocar(arcos, estado, Camada.A_PE_DEPOIS, acesso);
    } else {
      trocar(arcos, estado, Camada.ONIBUS, acesso + ESPERA_ONIBUS_MIN);
    }
    return arcos;
  }

  static List<Arco> arcosIntegrados(GrafoCorredorSePiedade grafo, Estado estado) {
    RedeMetro metro = grafo.redeMetro();
    String no = estado.no();
    boolean estacao = metro.ehEstacao(no);
    List<Arco> arcos = new ArrayList<>();
    if (estado.camada() == Camada.METRO) {
      deslocamentos(arcos, metro.trilhos(no), Camada.METRO);
      trocar(arcos, estado, Camada.A_PE_DEPOIS, 0);
      if (metro.ehTerminal(no)) {
        trocar(arcos, estado, Camada.ONIBUS_DEPOIS, ESPERA_ONIBUS_MIN);
      }
      return arcos;
    }

    boolean deOnibus = estado.camada().modal() == Modal.COLETIVO;
    if (!estacao) {
      deslocamentos(arcos, grafo.vizinhos(no), estado.camada());
    }
    // Ônibus só chega e sai de estação que tem Terminal Integrado.
    metro.acessos(no).stream()
        .filter(viz -> !deOnibus || (metro.ehTerminal(estacao ? no : viz.id())))
        .forEach(viz -> deslocamentos(arcos, List.of(viz), estado.camada()));

    switch (estado.camada()) {
      case A_PE_ANTES -> {
        if (estacao) {
          trocar(arcos, estado, Camada.METRO, ESPERA_METRO_MIN);
        } else {
          trocar(arcos, estado, Camada.ONIBUS, minutosAteParada(grafo, no) + ESPERA_ONIBUS_MIN);
        }
      }
      case ONIBUS -> {
        if (metro.ehTerminal(no)) {
          trocar(arcos, estado, Camada.METRO, ESPERA_METRO_MIN);
        }
      }
      case ONIBUS_DEPOIS -> {
        if (!estacao) {
          trocar(arcos, estado, Camada.A_PE_DEPOIS, minutosAteParada(grafo, no));
        }
      }
      default -> {
        // A_PE_DEPOIS: só caminha.
      }
    }
    return arcos;
  }

  private static void deslocamentos(List<Arco> arcos, List<GrafoCorredorSePiedade.Vizinho> vizinhos, Camada camada) {
    Modal modal = camada.modal();
    double porKm = 60 / CatalogoService.velocidadePadraoKmh(modal);
    for (GrafoCorredorSePiedade.Vizinho viz : vizinhos) {
      arcos.add(new Arco(
          new Estado(viz.id(), camada),
          BuscaCaminho.pesoAresta(viz, modal) * porKm,
          viz.km() * porKm,
          viz.km()));
    }
  }

  private static void trocar(List<Arco> arcos, Estado estado, Camada para, double minutos) {
    arcos.add(new Arco(new Estado(estado.no(), para), minutos, minutos, 0));
  }

  private static double minutosAteParada(GrafoCorredorSePiedade grafo, String no) {
    return grafo.metrosAteParada(no) / 1000 * 60 / CatalogoService.velocidadePadraoKmh(Modal.PE);
  }

  /** Tempo em linha reta na maior velocidade da rede: nunca superestima o custo restante. */
  static double estimativa(GrafoCorredorSePiedade grafo, String de, String para, Modal maisRapido) {
    double km = Geografia.distanciaHaversineKm(no(grafo, de).coordenada(), no(grafo, para).coordenada());
    return km * 60 / CatalogoService.velocidadePadraoKmh(maisRapido);
  }
}
