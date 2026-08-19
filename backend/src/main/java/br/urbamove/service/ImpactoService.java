package br.urbamove.service;

import java.util.List;

import org.springframework.stereotype.Service;

import br.urbamove.model.EstatisticasSemana;
import br.urbamove.model.Perfil;
import br.urbamove.model.ViagemSalva;

@Service
public class ImpactoService {

  private static final long SEMANA_MS = 7L * 24 * 60 * 60 * 1000;

  public EstatisticasSemana daSemana(Perfil perfil) {
    long agora = System.currentTimeMillis();
    List<ViagemSalva> viagens = perfil.viagens().stream()
        .filter(viagem -> {
          try {
            return agora - java.time.Instant.parse(viagem.em()).toEpochMilli() <= SEMANA_MS;
          } catch (RuntimeException erro) {
            return false;
          }
        })
        .toList();

    double evitadoG = viagens.stream()
        .mapToDouble(viagem -> Math.max(0, viagem.co2CarroG() - viagem.co2g()))
        .sum();
    double kmAtivos = viagens.stream()
        .filter(viagem -> "pe".equals(viagem.modal()) || "bicicleta".equals(viagem.modal()))
        .mapToDouble(ViagemSalva::km)
        .sum();
    int viagensColetivo = (int) viagens.stream()
        .filter(viagem -> "coletivo".equals(viagem.modal()))
        .count();

    return new EstatisticasSemana(viagens, evitadoG / 1000.0, kmAtivos, viagensColetivo);
  }
}
