package br.urbamove.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.model.CustoModal;
import br.urbamove.model.Lugar;
import br.urbamove.model.Modal;
import br.urbamove.model.RiscoViario;
import br.urbamove.model.RotaComparada;
import br.urbamove.model.SeloOds;
import br.urbamove.model.TrechoGoogle;

@Service
public class ComparadorService {

  private final CatalogoService catalogo;
  private final GoogleRotasService googleRotas;
  private final UrbamoveProperties propriedades;
  private final RiscoViarioService riscoViario;

  public ComparadorService(
      CatalogoService catalogo,
      GoogleRotasService googleRotas,
      UrbamoveProperties propriedades,
      RiscoViarioService riscoViario
  ) {
    this.catalogo = catalogo;
    this.googleRotas = googleRotas;
    this.propriedades = propriedades;
    this.riscoViario = riscoViario;
  }

  public List<RotaComparada> comparar(Lugar origem, Lugar destino) {
    List<RotaComparada> rotas = new ArrayList<>();
    for (Modal modal : Modal.values()) {
      rotas.add(rotaDoModal(modal, origem, destino));
    }
    return rotas;
  }

  public List<RotaComparada> ordenarPorSustentabilidade(List<RotaComparada> rotas) {
    return rotas.stream()
        .sorted(
            Comparator.comparingInt((RotaComparada rota) ->
                    rota.riscoViario() == null ? 0 : rota.riscoViario().pesoOrdenacao())
                .thenComparingInt(RotaComparada::co2g)
                .thenComparingInt(RotaComparada::minutos)
        )
        .toList();
  }

  private RotaComparada rotaDoModal(Modal modal, Lugar origem, Lugar destino) {
    if (!propriedades.googleHabilitado()) {
      return rotaSimulada(modal, origem, destino);
    }
    TrechoGoogle google = googleRotas.pedir(modal, origem, destino);
    if (google == null || google.trajeto() == null || google.trajeto().size() < 2) {
      return rotaSimulada(modal, origem, destino);
    }
    return montarRota(modal, origem, destino, google.km(), google.minutos(), google.trajeto(), "google");
  }

  private RotaComparada rotaSimulada(Modal modal, Lugar origem, Lugar destino) {
    double[] de = {origem.lat(), origem.lng()};
    double[] para = {destino.lat(), destino.lng()};
    double linhaReta = Geografia.distanciaHaversineKm(de, para);
    double km = Geografia.arredondar1(linhaReta * catalogo.fatorRede(modal.getCodigo()));
    List<double[]> trajeto = modal == Modal.COLETIVO
        ? Geografia.trajetoViaHub(de, CatalogoService.CIDADE.hubColetivo(), para, 0.004)
        : Geografia.trajetoCurvo(de, para, curvaturaDoModal(modal));
    return montarRota(modal, origem, destino, km, minutosEstimados(modal, km), trajeto, "simulacao");
  }

  private RotaComparada montarRota(
      Modal modal,
      Lugar origem,
      Lugar destino,
      double km,
      int minutos,
      List<double[]> trajeto,
      String fonte
  ) {
    RiscoViario risco = riscoViario.avaliar(modal, origem, destino);
    List<String> notas = new ArrayList<>(notasDoModal(modal, origem, destino, km, fonte));
    if (risco.resumo() != null && !risco.resumo().isBlank()) {
      notas.add(0, risco.resumo());
    }
    return new RotaComparada(
        modal.getCodigo(),
        modal.getRotulo(),
        km,
        minutos,
        custoDoModal(modal, km),
        (int) Math.round(km * catalogo.co2PorKm(modal.getCodigo())),
        (int) Math.round(km * catalogo.kcalPorKm(modal.getCodigo())),
        trajeto,
        selosDoModal(modal, origem, destino, km, risco.inviavel()),
        notas,
        modal == Modal.COLETIVO && Boolean.TRUE.equals(origem.metro()) && Boolean.TRUE.equals(destino.metro()),
        fonte,
        risco
    );
  }

  private int minutosEstimados(Modal modal, double km) {
    int espera = modal == Modal.COLETIVO ? 8 : modal == Modal.CARRO ? 4 : 0;
    return Math.max(4, (int) Math.round((km / catalogo.velocidadeKmh(modal.getCodigo())) * 60 + espera));
  }

  private double custoDoModal(Modal modal, double km) {
    CustoModal regra = catalogo.custo(modal.getCodigo());
    return Math.round((regra.fixo() + regra.porKm() * km) * 100.0) / 100.0;
  }

  private static List<SeloOds> selosDoModal(
      Modal modal,
      Lugar origem,
      Lugar destino,
      double km,
      boolean inviavel
  ) {
    if (modal == Modal.PE || modal == Modal.BICICLETA) {
      List<SeloOds> lista = new ArrayList<>(List.of(
          new SeloOds("11", "11.2"),
          new SeloOds("13", "13.3"),
          new SeloOds("3", "atividade física")
      ));
      if (km < 8 && !inviavel) {
        lista.add(new SeloOds("3", "3.6"));
      }
      return lista;
    }
    if (modal == Modal.COLETIVO) {
      List<SeloOds> lista = new ArrayList<>(List.of(
          new SeloOds("11", "11.2"),
          new SeloOds("13", "13.3"),
          new SeloOds("7", "7.2")
      ));
      if (Boolean.TRUE.equals(origem.metro()) && Boolean.TRUE.equals(destino.metro())) {
        lista.add(new SeloOds("10", "10.2"));
      }
      return lista;
    }
    return List.of(
        new SeloOds("11", "11.6"),
        new SeloOds("3", "3.6")
    );
  }

  private static List<String> notasDoModal(
      Modal modal,
      Lugar origem,
      Lugar destino,
      double km,
      String fonte
  ) {
    List<String> lista = new ArrayList<>();
    if ("google".equals(fonte)) {
      lista.add("Distância, tempo e traçado vêm da Routes API do Google.");
    }
    if (modal == Modal.PE && km > 5) {
      lista.add("Distância longa a pé: compare com bike ou coletivo.");
    }
    if (modal == Modal.BICICLETA && Boolean.FALSE.equals(origem.ciclovia()) && Boolean.FALSE.equals(destino.ciclovia())) {
      lista.add("Trecho com pouca ciclovia mapeada no entorno.");
    }
    if (modal == Modal.COLETIVO) {
      lista.add("Parte do trecho pode usar o metrô/VLT da Região Metropolitana, elétrico (ODS 7.2).");
      if (Boolean.TRUE.equals(origem.metro()) && Boolean.TRUE.equals(destino.metro())) {
        lista.add("Origem e destino têm estação: menos transferências no trecho coletivo.");
      }
      if ("simulacao".equals(fonte)) {
        lista.add("Traçado estimado para este trecho de coletivo.");
      }
    }
    if (modal == Modal.CARRO) {
      lista.add("Use como baseline: o painel compara o CO₂ evitado em relação a este modal.");
    }
    return lista;
  }

  private static double curvaturaDoModal(Modal modal) {
    if (modal == Modal.PE) {
      return 0.002;
    }
    if (modal == Modal.BICICLETA) {
      return -0.006;
    }
    return 0.01;
  }
}
