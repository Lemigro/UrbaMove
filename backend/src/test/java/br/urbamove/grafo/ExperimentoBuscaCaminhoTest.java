package br.urbamove.grafo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.Test;

import br.urbamove.model.Modal;
import br.urbamove.service.Geografia;

/** Experimento reprodutível: gera target/experimento.csv com tempo (ms) e vértices expandidos. */
class ExperimentoBuscaCaminhoTest {

  private static final int AQUECIMENTO = 200;
  private static final int REPETICOES = 30;

  private final GrafoCorredorSePiedade grafo = new GrafoCorredorSePiedade();
  private final List<String> linhas = new ArrayList<>(List.of(
      "cenario;origem;destino;modal;ms_dijkstra;ms_astar;expandidos_dijkstra;expandidos_astar"));

  private static final class Resumo {
    int casos;
    int menos;
    int igual;
    int mais;
    long expandidosD;
    long expandidosA;
    double msD;
    double msA;

    void somar(int d, int a, double tempoD, double tempoA) {
      casos++;
      expandidosD += d;
      expandidosA += a;
      msD += tempoD;
      msA += tempoA;
      if (a < d) {
        menos++;
      } else if (a == d) {
        igual++;
      } else {
        mais++;
      }
    }

    String texto(String nome) {
      return String.format(Locale.ROOT,
          "RESUMO %s casos=%d expD=%.2f expA=%.2f msD=%.4f msA=%.4f menos=%d igual=%d mais=%d",
          nome, casos, (double) expandidosD / casos, (double) expandidosA / casos,
          msD / casos, msA / casos, menos, igual, mais);
    }
  }

  @Test
  void medeDijkstraEAEstrela() throws IOException {
    for (int i = 0; i < AQUECIMENTO; i++) {
      for (NoGrafo destino : grafo.nos()) {
        BuscaCaminho.dijkstra(grafo, "se", destino.id(), Modal.CARRO);
        BuscaCaminho.aEstrela(grafo, "se", destino.id(), Modal.CARRO);
        BuscaMultimodal.dijkstra(grafo, "se", destino.id());
        BuscaMultimodal.aEstrela(grafo, "se", destino.id());
        BuscaMultimodal.dijkstraIntegrado(grafo, "se", destino.id());
        BuscaMultimodal.aEstrelaIntegrado(grafo, "se", destino.id());
      }
    }

    Resumo porModal = new Resumo();
    Resumo multimodal = new Resumo();
    Resumo integrado = new Resumo();
    for (NoGrafo origem : grafo.nos()) {
      for (NoGrafo destino : grafo.nos()) {
        if (origem.id().equals(destino.id())) {
          continue;
        }
        String o = origem.id();
        String d = destino.id();
        for (Modal modal : Modal.values()) {
          int expD = BuscaCaminho.dijkstra(grafo, o, d, modal).nosVisitados();
          int expA = BuscaCaminho.aEstrela(grafo, o, d, modal).nosVisitados();
          double msD = medianaMs(() -> BuscaCaminho.dijkstra(grafo, o, d, modal));
          double msA = medianaMs(() -> BuscaCaminho.aEstrela(grafo, o, d, modal));
          porModal.somar(expD, expA, msD, msA);
          registrar("modal_unico", o, d, modal.getCodigo(), msD, msA, expD, expA);
        }
        BuscaMultimodal.Resultado md = BuscaMultimodal.dijkstra(grafo, o, d);
        BuscaMultimodal.Resultado ma = BuscaMultimodal.aEstrela(grafo, o, d);
        assertEquals(md.custo(), ma.custo(), 1e-9, "multimodal " + o + "->" + d);
        assertTrue(!md.embarques().isEmpty() && !md.desembarques().isEmpty());
        double msD = medianaMs(() -> BuscaMultimodal.dijkstra(grafo, o, d));
        double msA = medianaMs(() -> BuscaMultimodal.aEstrela(grafo, o, d));
        multimodal.somar(md.estadosExpandidos(), ma.estadosExpandidos(), msD, msA);
        registrar("multimodal", o, d, "pe+coletivo", msD, msA, md.estadosExpandidos(), ma.estadosExpandidos());

        BuscaMultimodal.Resultado id = BuscaMultimodal.dijkstraIntegrado(grafo, o, d);
        BuscaMultimodal.Resultado ia = BuscaMultimodal.aEstrelaIntegrado(grafo, o, d);
        assertEquals(id.custo(), ia.custo(), 1e-9, "integrado " + o + "->" + d);
        assertTrue(id.estados().stream().anyMatch(e -> e.camada() == BuscaMultimodal.Camada.METRO));
        double msID = medianaMs(() -> BuscaMultimodal.dijkstraIntegrado(grafo, o, d));
        double msIA = medianaMs(() -> BuscaMultimodal.aEstrelaIntegrado(grafo, o, d));
        integrado.somar(id.estadosExpandidos(), ia.estadosExpandidos(), msID, msIA);
        registrar("integrado", o, d, "pe+onibus+metro", msID, msIA, id.estadosExpandidos(), ia.estadosExpandidos());
      }
    }
    Files.createDirectories(Path.of("target"));
    Files.write(Path.of("target", "experimento.csv"), linhas, StandardCharsets.UTF_8);
    System.out.println(porModal.texto("modal_unico"));
    System.out.println(multimodal.texto("multimodal"));
    System.out.println(integrado.texto("integrado"));
  }

  @Test
  void redeIntegradaTemHeuristicaConsistenteETrocaSoEmTerminal() {
    RedeMetro metro = grafo.redeMetro();
    Set<BuscaMultimodal.Estado> estados = new HashSet<>();
    Deque<BuscaMultimodal.Estado> fila = new ArrayDeque<>();
    for (NoGrafo no : grafo.nos()) {
      fila.add(new BuscaMultimodal.Estado(no.id(), BuscaMultimodal.Camada.A_PE_ANTES));
    }
    estados.addAll(fila);
    int arcos = 0;
    while (!fila.isEmpty()) {
      BuscaMultimodal.Estado estado = fila.poll();
      for (BuscaMultimodal.Arco arco : BuscaMultimodal.arcosIntegrados(grafo, estado)) {
        arcos++;
        BuscaMultimodal.Estado para = arco.para();
        for (NoGrafo destino : grafo.nos()) {
          double hDe = BuscaMultimodal.estimativa(grafo, estado.no(), destino.id(), Modal.METRO);
          double hPara = BuscaMultimodal.estimativa(grafo, para.no(), destino.id(), Modal.METRO);
          assertTrue(hDe <= arco.custo() + hPara + 1e-9, "inconsistente: " + estado + " -> " + para);
        }
        boolean metroOnibus = (estado.camada() == BuscaMultimodal.Camada.METRO
            && para.camada() == BuscaMultimodal.Camada.ONIBUS_DEPOIS)
            || (estado.camada() == BuscaMultimodal.Camada.ONIBUS && para.camada() == BuscaMultimodal.Camada.METRO);
        if (metroOnibus) {
          assertTrue(metro.ehTerminal(estado.no()), "troca fora de terminal: " + estado);
        }
        if (estados.add(para)) {
          fila.add(para);
        }
      }
    }
    System.out.println("RESUMO rede_integrada estados=" + estados.size() + " arcos=" + arcos);
  }

  @Test
  void pesoDeTodaArestaNaoFicaAbaixoDaHeuristica() {
    double menorRazao = Double.POSITIVE_INFINITY;
    for (NoGrafo no : grafo.nos()) {
      for (GrafoCorredorSePiedade.Vizinho viz : grafo.vizinhos(no.id())) {
        double reta = Geografia.distanciaHaversineKm(no.coordenada(), grafo.no(viz.id()).coordenada());
        for (Modal modal : Modal.values()) {
          menorRazao = Math.min(menorRazao, BuscaCaminho.pesoAresta(viz, modal) / reta);
        }
      }
    }
    System.out.println(String.format(Locale.ROOT, "RESUMO menor_razao_peso_reta=%.4f", menorRazao));
    assertTrue(menorRazao >= 1.0);
  }

  private void registrar(String cenario, String o, String d, String modal,
      double msD, double msA, int expD, int expA) {
    linhas.add(String.format(Locale.ROOT, "%s;%s;%s;%s;%.4f;%.4f;%d;%d",
        cenario, o, d, modal, msD, msA, expD, expA));
  }

  private static double medianaMs(Runnable busca) {
    double[] tempos = new double[REPETICOES];
    for (int i = 0; i < REPETICOES; i++) {
      long inicio = System.nanoTime();
      busca.run();
      tempos[i] = (System.nanoTime() - inicio) / 1_000_000.0;
    }
    Arrays.sort(tempos);
    return tempos[REPETICOES / 2];
  }
}
