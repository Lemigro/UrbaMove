package br.urbamove.grafo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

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
      }
    }

    Resumo porModal = new Resumo();
    Resumo multimodal = new Resumo();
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
      }
    }
    Files.createDirectories(Path.of("target"));
    Files.write(Path.of("target", "experimento.csv"), linhas, StandardCharsets.UTF_8);
    System.out.println(porModal.texto("modal_unico"));
    System.out.println(multimodal.texto("multimodal"));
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
