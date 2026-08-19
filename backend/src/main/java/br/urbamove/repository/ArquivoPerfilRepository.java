package br.urbamove.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.urbamove.config.UrbamoveProperties;
import br.urbamove.model.Perfil;
import br.urbamove.model.ViagemSalva;

@Repository
@ConditionalOnMissingBean(JdbcTemplate.class)
public class ArquivoPerfilRepository implements PerfilRepository {

  private static final Logger log = LoggerFactory.getLogger(ArquivoPerfilRepository.class);

  private final ObjectMapper mapper;
  private final Path pasta;
  private final Object trava = new Object();

  public ArquivoPerfilRepository(ObjectMapper mapper, UrbamoveProperties propriedades) {
    this.mapper = mapper;
    this.pasta = Path.of(propriedades.getDadosLocais()).toAbsolutePath().normalize();
  }

  @Override
  public Perfil ler(String perfilId) {
    synchronized (trava) {
      return lerInterno(perfilId);
    }
  }

  @Override
  public Perfil definirIdentidade(String perfilId, String nome, String email) {
    synchronized (trava) {
      Perfil atual = lerInterno(perfilId);
      Perfil proximo = new Perfil(nome, email, atual.metaSemanalKg(), atual.viagens());
      gravar(perfilId, proximo);
      return proximo;
    }
  }

  @Override
  public Perfil salvarViagem(String perfilId, ViagemSalva viagem) {
    synchronized (trava) {
      Perfil atual = lerInterno(perfilId);
      List<ViagemSalva> viagens = new ArrayList<>();
      viagens.add(viagem);
      viagens.addAll(atual.viagens());
      if (viagens.size() > 80) {
        viagens = new ArrayList<>(viagens.subList(0, 80));
      }
      Perfil proximo = new Perfil(atual.nome(), atual.email(), atual.metaSemanalKg(), List.copyOf(viagens));
      gravar(perfilId, proximo);
      return proximo;
    }
  }

  @Override
  public Perfil editarViagem(String perfilId, String viagemId, String origemNome, String destinoNome) {
    synchronized (trava) {
      Perfil atual = lerInterno(perfilId);
      boolean achou = false;
      List<ViagemSalva> viagens = new ArrayList<>();
      for (ViagemSalva viagem : atual.viagens()) {
        if (viagem.id().equals(viagemId)) {
          achou = true;
          viagens.add(new ViagemSalva(
              viagem.id(),
              viagem.em(),
              origemNome,
              destinoNome,
              viagem.origemId(),
              viagem.destinoId(),
              viagem.modal(),
              viagem.km(),
              viagem.co2g(),
              viagem.co2CarroG(),
              viagem.calorias(),
              viagem.custoBrl()
          ));
        } else {
          viagens.add(viagem);
        }
      }
      if (!achou) {
        throw new IllegalArgumentException("Viagem não encontrada.");
      }
      Perfil proximo = new Perfil(atual.nome(), atual.email(), atual.metaSemanalKg(), List.copyOf(viagens));
      gravar(perfilId, proximo);
      return proximo;
    }
  }

  @Override
  public Perfil removerViagem(String perfilId, String viagemId) {
    synchronized (trava) {
      Perfil atual = lerInterno(perfilId);
      List<ViagemSalva> viagens = atual.viagens().stream()
          .filter(viagem -> !viagem.id().equals(viagemId))
          .toList();
      if (viagens.size() == atual.viagens().size()) {
        throw new IllegalArgumentException("Viagem não encontrada.");
      }
      Perfil proximo = new Perfil(atual.nome(), atual.email(), atual.metaSemanalKg(), viagens);
      gravar(perfilId, proximo);
      return proximo;
    }
  }

  @Override
  public Perfil definirMetaSemanalKg(String perfilId, double kg) {
    synchronized (trava) {
      Perfil atual = lerInterno(perfilId);
      Perfil proximo = new Perfil(atual.nome(), atual.email(), kg, atual.viagens());
      gravar(perfilId, proximo);
      return proximo;
    }
  }

  private Perfil lerInterno(String perfilId) {
    Path arquivo = arquivoDe(perfilId);
    try {
      if (!Files.exists(arquivo)) {
        return Perfil.vazio();
      }
      Perfil lido = mapper.readValue(arquivo.toFile(), Perfil.class);
      if (lido == null) {
        return Perfil.vazio();
      }
      double meta = lido.metaSemanalKg() > 0 ? lido.metaSemanalKg() : 4;
      return new Perfil(lido.nome(), lido.email(), meta, List.copyOf(lido.viagens()));
    } catch (IOException erro) {
      log.warn("Não foi possível ler o perfil local: {}", erro.toString());
      return Perfil.vazio();
    }
  }

  private void gravar(String perfilId, Perfil perfil) {
    Path arquivo = arquivoDe(perfilId);
    try {
      Files.createDirectories(arquivo.getParent());
      mapper.writerWithDefaultPrettyPrinter().writeValue(arquivo.toFile(), perfil);
    } catch (IOException erro) {
      throw new IllegalStateException("Não foi possível gravar o perfil local.", erro);
    }
  }

  private Path arquivoDe(String perfilId) {
    if (perfilId == null || perfilId.isBlank() || "local".equals(perfilId)) {
      return pasta.resolve("perfil.json");
    }
    String seguro = perfilId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._+-]", "_");
    if (seguro.length() > 80) {
      seguro = seguro.substring(0, 80);
    }
    return pasta.resolve("perfil-" + seguro + ".json");
  }
}
