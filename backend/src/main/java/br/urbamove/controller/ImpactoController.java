package br.urbamove.controller;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.urbamove.model.Lugar;
import br.urbamove.model.Modal;
import br.urbamove.model.PedidoEdicaoViagem;
import br.urbamove.model.PedidoPerfil;
import br.urbamove.model.PedidoViagem;
import br.urbamove.model.Perfil;
import br.urbamove.model.RespostaImpacto;
import br.urbamove.model.RotaComparada;
import br.urbamove.model.ViagemSalva;
import br.urbamove.repository.PerfilRepository;
import br.urbamove.service.ComparadorService;
import br.urbamove.service.ImpactoService;

@RestController
@RequestMapping("/api")
public class ImpactoController {

  private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

  private final PerfilRepository perfis;
  private final ImpactoService impacto;
  private final ComparadorService comparador;

  public ImpactoController(
      PerfilRepository perfis,
      ImpactoService impacto,
      ComparadorService comparador
  ) {
    this.perfis = perfis;
    this.impacto = impacto;
    this.comparador = comparador;
  }

  @GetMapping("/impacto")
  public RespostaImpacto impacto(
      @RequestHeader(value = "X-Perfil-Email", required = false) String emailCabecalho
  ) {
    return responder(perfis.ler(idPerfil(emailCabecalho)));
  }

  @PatchMapping("/perfil")
  public RespostaImpacto perfil(
      @RequestBody PedidoPerfil pedido,
      @RequestHeader(value = "X-Perfil-Email", required = false) String emailCabecalho
  ) {
    if (pedido == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe o perfil.");
    }

    boolean temIdentidade = preenchido(pedido.nome()) || preenchido(pedido.email());
    boolean temMeta = pedido.metaSemanalKg() != null;
    if (!temIdentidade && !temMeta) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe nome e e-mail ou a meta semanal.");
    }

    String id = idPerfil(preenchido(pedido.email()) ? pedido.email() : emailCabecalho);

    if (temIdentidade) {
      String nome = pedido.nome() == null ? "" : pedido.nome().trim();
      String email = pedido.email() == null ? "" : pedido.email().trim().toLowerCase(Locale.ROOT);
      if (nome.length() < 2 || nome.length() > 80) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Informe seu nome.");
      }
      if (!EMAIL.matcher(email).matches() || email.length() > 120) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Informe um e-mail válido.");
      }
      id = idPerfil(email);
      perfis.definirIdentidade(id, nome, email);
    }

    if (temMeta) {
      Double kg = pedido.metaSemanalKg();
      if (kg == null || !Double.isFinite(kg) || kg <= 0) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Informe uma meta semanal válida, em kg.");
      }
      return responder(perfis.definirMetaSemanalKg(id, kg));
    }

    return responder(perfis.ler(id));
  }

  @PostMapping("/viagens")
  @ResponseStatus(HttpStatus.CREATED)
  public RespostaImpacto viagens(
      @RequestBody PedidoViagem pedido,
      @RequestHeader(value = "X-Perfil-Email", required = false) String emailCabecalho
  ) {
    Lugar origem = pedido == null ? null : pedido.origem();
    Lugar destino = pedido == null ? null : pedido.destino();
    if (origem == null || destino == null || !origem.valido() || !destino.valido() || origem.mesmoPonto(destino)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Trecho inválido.");
    }

    Modal modal;
    try {
      modal = Modal.from(pedido.modal());
    } catch (IllegalArgumentException erro) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Modal inválido.");
    }

    origem = origem.normalizado();
    destino = destino.normalizado();
    List<RotaComparada> rotas = comparador.comparar(origem, destino, "manha", "seco");
    RotaComparada escolhida = rotas.stream()
        .filter(rota -> modal.getCodigo().equals(rota.modal()))
        .findFirst()
        .orElse(null);
    RotaComparada carro = rotas.stream()
        .filter(rota -> "carro".equals(rota.modal()))
        .findFirst()
        .orElse(null);
    if (escolhida == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Não foi possível calcular a rota.");
    }

    Perfil perfil = perfis.salvarViagem(idPerfil(emailCabecalho), new ViagemSalva(
        UUID.randomUUID().toString(),
        Instant.now().toString(),
        origem.nome(),
        destino.nome(),
        origem.id(),
        destino.id(),
        escolhida.modal(),
        escolhida.km(),
        escolhida.co2g(),
        carro == null ? escolhida.co2g() : carro.co2g(),
        escolhida.calorias(),
        escolhida.custoBrl()
    ));
    return responder(perfil);
  }

  @PatchMapping("/viagens/{id}")
  public RespostaImpacto editarViagem(
      @PathVariable String id,
      @RequestBody PedidoEdicaoViagem pedido,
      @RequestHeader(value = "X-Perfil-Email", required = false) String emailCabecalho
  ) {
    String origemNome = pedido == null || pedido.origemNome() == null ? "" : pedido.origemNome().trim();
    String destinoNome = pedido == null || pedido.destinoNome() == null ? "" : pedido.destinoNome().trim();
    if (origemNome.length() < 2 || origemNome.length() > 160) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe a origem.");
    }
    if (destinoNome.length() < 2 || destinoNome.length() > 160) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Informe o destino.");
    }
    try {
      UUID.fromString(id);
    } catch (IllegalArgumentException erro) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Viagem inválida.");
    }
    try {
      return responder(perfis.editarViagem(idPerfil(emailCabecalho), id, origemNome, destinoNome));
    } catch (IllegalArgumentException erro) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Viagem não encontrada.");
    }
  }

  @DeleteMapping("/viagens/{id}")
  public RespostaImpacto removerViagem(
      @PathVariable String id,
      @RequestHeader(value = "X-Perfil-Email", required = false) String emailCabecalho
  ) {
    try {
      UUID.fromString(id);
    } catch (IllegalArgumentException erro) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Viagem inválida.");
    }
    try {
      return responder(perfis.removerViagem(idPerfil(emailCabecalho), id));
    } catch (IllegalArgumentException erro) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Viagem não encontrada.");
    }
  }

  private RespostaImpacto responder(Perfil perfil) {
    return new RespostaImpacto(perfil, impacto.daSemana(perfil));
  }

  private static boolean preenchido(String valor) {
    return valor != null && !valor.isBlank();
  }

  private static String idPerfil(String email) {
    if (!preenchido(email)) {
      return "local";
    }
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
