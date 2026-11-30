package br.urbamove.service;

import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.urbamove.model.Lugar;
import br.urbamove.model.Modal;
import br.urbamove.model.RiscoViario;

@Service
public class RiscoViarioService {

  private static final String RECURSO = "/mapas/risco-viario-bairros.json";
  private static final String RESUMO_OLINDA = "Olinda (RENAEST, 2025): 458 sinistros e 31 óbitos registrados. "
      + "Entre 2021 e 2025, 107 pessoas morreram em sinistros no município, e a via com mais registros é a Pan Nordestina "
      + "(340 sinistros, 19 óbitos). A classificação por bairro não está disponível para Olinda.";
  private static final String RESUMO_JABOATAO = "Jaboatão dos Guararapes (RENAEST, 2025): 535 sinistros e 49 óbitos registrados. "
      + "Entre 2021 e 2025, 219 pessoas morreram em sinistros no município, e a via com mais registros é a Avenida Bernardo Vieira de Melo "
      + "(170 sinistros, 4 óbitos). A classificação por bairro não está disponível para Jaboatão dos Guararapes.";

  private final Map<String, JsonNode> bairros;
  private final String recorte;

  public RiscoViarioService(ObjectMapper mapper) {
    try (InputStream entrada = RiscoViarioService.class.getResourceAsStream(RECURSO)) {
      if (entrada == null) {
        throw new IOException("Recurso ausente: " + RECURSO);
      }
      JsonNode raiz = mapper.readTree(entrada);
      this.recorte = raiz.path("recorte").asText("");
      Map<String, JsonNode> mapa = new LinkedHashMap<>();
      JsonNode lista = raiz.path("bairros");
      lista.fields().forEachRemaining(entradaBairro -> mapa.put(entradaBairro.getKey(), entradaBairro.getValue()));
      this.bairros = Map.copyOf(mapa);
    } catch (IOException erro) {
      throw new IllegalStateException("Não foi possível ler os dados de risco viário.", erro);
    }
  }

  public RiscoViario avaliar(Modal modal, Lugar origem, Lugar destino) {
    List<String> municipios = new ArrayList<>();
    List<String> resumos = new ArrayList<>();
    if (ehOlinda(origem) || ehOlinda(destino)) {
      municipios.add("Olinda");
      resumos.add(RESUMO_OLINDA);
    }
    if (ehJaboatao(origem) || ehJaboatao(destino)) {
      municipios.add("Jaboatão dos Guararapes");
      resumos.add(RESUMO_JABOATAO);
    }
    if (!municipios.isEmpty()) {
      return new RiscoViario("municipal", false, String.join(" ", resumos), municipios);
    }
    JsonNode a = buscar(origem);
    JsonNode b = buscar(destino);
    boolean recife = ehRecife(origem) || ehRecife(destino) || a != null || b != null;
    if (!recife) {
      return RiscoViario.indisponivel(
          "O indicador de sinistros cobre Recife. Neste município o risco viário não foi classificado."
      );
    }
    if (a == null && b == null) {
      return RiscoViario.indisponivel(
          "Não foi possível associar o bairro à base de sinistros. O indicador não foi aplicado neste trecho."
      );
    }

    List<JsonNode> usados = new ArrayList<>();
    if (a != null) {
      usados.add(a);
    }
    if (b != null && (a == null || !nome(a).equalsIgnoreCase(nome(b)))) {
      usados.add(b);
    }

    String nivel = piorNivel(usados);
    boolean alertaAtivo = usados.stream().anyMatch(item -> item.path("alertaAtivo").asBoolean(false));
    boolean ativo = modal == Modal.PE || modal == Modal.BICICLETA;
    boolean inviavel = ativo && alertaAtivo;
    List<String> nomes = usados.stream().map(this::nome).toList();
    return new RiscoViario(nivel, inviavel, resumo(modal, nivel, inviavel, usados), nomes);
  }

  private JsonNode buscar(Lugar lugar) {
    if (lugar == null) {
      return null;
    }
    if (lugar.cidade() != null && !lugar.cidade().isBlank() && !"Recife".equals(lugar.cidade())) {
      return null;
    }
    String chave = chaveBairro(lugar.bairro());
    if (chave.isBlank()) {
      return null;
    }
    JsonNode exato = bairros.get(chave);
    if (exato != null) {
      return exato;
    }
    for (var entrada : bairros.entrySet()) {
      if (entrada.getKey().contains(chave) || chave.contains(entrada.getKey())) {
        if (Math.min(chave.length(), entrada.getKey().length()) >= 5) {
          return entrada.getValue();
        }
      }
    }
    return null;
  }

  private static boolean ehRecife(Lugar lugar) {
    return lugar != null && "Recife".equals(lugar.cidade());
  }

  private static boolean ehOlinda(Lugar lugar) {
    return lugar != null && "Olinda".equals(lugar.cidade());
  }

  private static boolean ehJaboatao(Lugar lugar) {
    return lugar != null && "Jaboatão dos Guararapes".equals(lugar.cidade());
  }

  private String nome(JsonNode bairro) {
    String rotulo = bairro.path("nome").asText("");
    if (!rotulo.isBlank()) {
      return rotulo;
    }
    return "";
  }

  private static String piorNivel(List<JsonNode> usados) {
    int pior = 0;
    String nivel = "baixo";
    for (JsonNode item : usados) {
      String atual = item.path("nivel").asText("baixo");
      int peso = switch (atual) {
        case "alto" -> 2;
        case "medio" -> 1;
        default -> 0;
      };
      if (peso > pior) {
        pior = peso;
        nivel = atual;
      }
    }
    return nivel;
  }

  private String resumo(Modal modal, String nivel, boolean inviavel, List<JsonNode> usados) {
    String nomes = String.join(" e ", usados.stream().map(this::nome).map(this::titulo).toList());
    if (inviavel) {
      return "Trecho pouco recomendável a " + (modal == Modal.PE ? "pé" : "bicicleta")
          + " em " + nomes
          + ": histórico elevado de sinistros com pedestre ou ciclista. Prefira o coletivo. "
          + recorte;
    }
    if ("alto".equals(nivel)) {
      return "Atenção: histórico alto de acidentes em " + nomes
          + " — sobretudo a pé ou de bicicleta.";
    }
    if ("medio".equals(nivel)) {
      return "Risco médio de trânsito em " + nomes + " (histórico de acidentes).";
    }
    return "Poucos acidentes registrados em " + nomes + " neste recorte.";
  }

  private String titulo(String nome) {
    if (nome == null || nome.isBlank()) {
      return nome;
    }
    String[] partes = nome.toLowerCase(Locale.ROOT).split(" ");
    StringBuilder saida = new StringBuilder();
    for (String parte : partes) {
      if (parte.isBlank()) {
        continue;
      }
      if (!saida.isEmpty()) {
        saida.append(' ');
      }
      saida.append(parte.substring(0, 1).toUpperCase(Locale.ROOT)).append(parte.substring(1));
    }
    return saida.toString();
  }

  static String chaveBairro(String nome) {
    if (nome == null) {
      return "";
    }
    String semAcento = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    return semAcento.toUpperCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
  }
}
