package br.urbamove.grafo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.urbamove.model.Lugar;
import br.urbamove.service.Geografia;

/**
 * Grafo acadêmico do corredor Sé de Olinda → Igreja da Piedade.
 * Duas espinhas (litorânea e interior) com cruzamentos permitem comparar caminhos.
 */
public final class GrafoCorredorSePiedade {

  public static final String ID_SE = "se";
  public static final String ID_PIEDADE = "piedade";

  /** viewbox Nominatim: minLon,minLat,maxLon,maxLat */
  public static final String VIEWBOX = "-34.945,-8.195,-34.855,-8.000";

  /** sul, oeste, norte, leste — bbox do corredor */
  public static final double[] BBOX = {-8.195, -34.945, -8.000, -34.855};

  private static final double SNAP_MAX_KM = 1.2;

  private final Map<String, NoGrafo> nos = new LinkedHashMap<>();
  private final Map<String, List<Vizinho>> adjacencia = new LinkedHashMap<>();
  private int arestasNaoDirigidas;
  private final Map<String, Double> metrosParada = new java.util.concurrent.ConcurrentHashMap<>();

  public GrafoCorredorSePiedade() {
    montar();
  }

  public Collection<NoGrafo> nos() {
    return nos.values();
  }

  public NoGrafo no(String id) {
    return nos.get(id);
  }

  public List<Vizinho> vizinhos(String id) {
    return adjacencia.getOrDefault(id, List.of());
  }

  public int quantidadeNos() {
    return nos.size();
  }

  public int quantidadeArestas() {
    return arestasNaoDirigidas;
  }

  public Lugar lugarSe() {
    NoGrafo n = nos.get(ID_SE);
    return new Lugar(ID_SE, n.nome(), "Alto da Sé", "Olinda", n.lat(), n.lng(), false, true);
  }

  public Lugar lugarPiedade() {
    NoGrafo n = nos.get(ID_PIEDADE);
    return new Lugar(ID_PIEDADE, n.nome(), "Piedade", "Jaboatão dos Guararapes", n.lat(), n.lng(), false, true);
  }

  public boolean dentroDoCorredor(double lat, double lng) {
    return lat >= BBOX[0] && lat <= BBOX[2] && lng >= BBOX[1] && lng <= BBOX[3];
  }

  /** Encontra o nó mais próximo; null se estiver longe demais do grafo. */
  public NoGrafo snap(double lat, double lng) {
    NoGrafo melhor = null;
    double melhorKm = Double.POSITIVE_INFINITY;
    double[] ponto = {lat, lng};
    for (NoGrafo no : nos.values()) {
      double km = Geografia.distanciaHaversineKm(ponto, no.coordenada());
      if (km < melhorKm) {
        melhorKm = km;
        melhor = no;
      }
    }
    if (melhor == null || melhorKm > SNAP_MAX_KM) {
      return null;
    }
    return melhor;
  }

  private void montar() {
    // Espinha litorânea (Av. Boa Viagem / orla)
    addNo(ID_SE, "Alto da Sé (Olinda)", -8.0097, -34.8561);
    addNo("marco_zero", "Marco Zero", -8.0630, -34.8711);
    addNo("cais", "Cais do Apolo", -8.0615, -34.8745);
    addNo("pina_n", "Pina (norte)", -8.0855, -34.8820);
    addNo("pina", "Pina", -8.0950, -34.8865);
    addNo("bv_n", "Boa Viagem (norte)", -8.1125, -34.8935);
    addNo("bv_c", "Boa Viagem (centro)", -8.1285, -34.8995);
    addNo("bv_s", "Boa Viagem (sul)", -8.1460, -34.9085);
    addNo("candeias", "Candeias", -8.1610, -34.9145);
    addNo(ID_PIEDADE, "Igreja da Piedade", -8.1765, -34.9182);

    // Espinha interior (Cons. Aguiar / Domingos Ferreira)
    addNo("derby", "Derby / Entrada da orla", -8.0780, -34.8885);
    addNo("aguiar_n", "Cons. Aguiar (norte)", -8.1140, -34.9005);
    addNo("aguiar_c", "Cons. Aguiar (centro)", -8.1310, -34.9060);
    addNo("aguiar_s", "Domingos Ferreira (sul)", -8.1490, -34.9130);

    // Litorânea
    ligar(ID_SE, "marco_zero", false, false);
    ligar("marco_zero", "cais", true, false);
    ligar("cais", "pina_n", true, false);
    ligar("pina_n", "pina", true, false);
    ligar("pina", "bv_n", true, false);
    ligar("bv_n", "bv_c", true, false);
    ligar("bv_c", "bv_s", true, false);
    ligar("bv_s", "candeias", true, false);
    ligar("candeias", ID_PIEDADE, true, false);

    // Acesso Sé → interior e cruzamentos orla ↔ interior
    ligar("marco_zero", "derby", false, true);
    ligar("cais", "derby", false, true);
    ligar("derby", "pina_n", false, false);
    ligar("derby", "aguiar_n", false, true);
    ligar("pina", "aguiar_n", false, false);
    ligar("bv_n", "aguiar_n", false, false);
    ligar("bv_c", "aguiar_c", false, false);
    ligar("bv_s", "aguiar_s", false, false);
    ligar("aguiar_n", "aguiar_c", false, true);
    ligar("aguiar_c", "aguiar_s", false, true);
    ligar("aguiar_s", "candeias", false, true);
    ligar("aguiar_s", ID_PIEDADE, false, true);
  }

  private void addNo(String id, String nome, double lat, double lng) {
    nos.put(id, new NoGrafo(id, nome, lat, lng));
    adjacencia.put(id, new ArrayList<>());
  }

  private void ligar(String a, String b, boolean litoranea, boolean interior) {
    NoGrafo na = nos.get(a);
    NoGrafo nb = nos.get(b);
    double km = Geografia.arredondar1(
        Geografia.distanciaHaversineKm(na.coordenada(), nb.coordenada()) * 1.15
    );
    double deficitCiclovia = (InfraestruturaUrbana.deficit(InfraestruturaUrbana.metrosAteCiclovia(na.coordenada()))
        + InfraestruturaUrbana.deficit(InfraestruturaUrbana.metrosAteCiclovia(nb.coordenada()))) / 2;
    double deficitParada = (InfraestruturaUrbana.deficit(metrosAteParada(a))
        + InfraestruturaUrbana.deficit(metrosAteParada(b))) / 2;
    adjacencia.get(a).add(new Vizinho(b, km, litoranea, interior, deficitCiclovia, deficitParada));
    adjacencia.get(b).add(new Vizinho(a, km, litoranea, interior, deficitCiclovia, deficitParada));
    arestasNaoDirigidas++;
  }

  private RedeMetro redeMetro;

  synchronized RedeMetro redeMetro() {
    if (redeMetro == null) {
      redeMetro = new RedeMetro(this);
    }
    return redeMetro;
  }

  public double metrosAteParada(String id) {
    return metrosParada.computeIfAbsent(id, chave -> InfraestruturaUrbana.metrosAteParada(nos.get(chave).coordenada()));
  }

  public record Vizinho(
      String id,
      double km,
      boolean litoranea,
      boolean interior,
      double deficitCiclovia,
      double deficitParada
  ) {}
}
