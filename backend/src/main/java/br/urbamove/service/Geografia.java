package br.urbamove.service;

import java.util.ArrayList;
import java.util.List;

public final class Geografia {

  private static final double TERRA_KM = 6371;

  private Geografia() {}

  public static double distanciaHaversineKm(double[] a, double[] b) {
    double dLat = paraRadianos(b[0] - a[0]);
    double dLng = paraRadianos(b[1] - a[1]);
    double lat1 = paraRadianos(a[0]);
    double lat2 = paraRadianos(b[0]);
    double h = Math.pow(Math.sin(dLat / 2), 2)
        + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLng / 2), 2);
    return 2 * TERRA_KM * Math.asin(Math.min(1, Math.sqrt(h)));
  }

  public static List<double[]> trajetoCurvo(double[] de, double[] para, double curvatura) {
    double mx = (de[0] + para[0]) / 2 + curvatura;
    double my = (de[1] + para[1]) / 2 + curvatura * 0.7;
    int passos = 14;
    List<double[]> pontos = new ArrayList<>();
    for (int i = 0; i <= passos; i++) {
      double t = i / (double) passos;
      double u = 1 - t;
      double lat = u * u * de[0] + 2 * u * t * mx + t * t * para[0];
      double lng = u * u * de[1] + 2 * u * t * my + t * t * para[1];
      pontos.add(new double[] {lat, lng});
    }
    return pontos;
  }

  public static List<double[]> trajetoViaHub(double[] de, double[] hub, double[] para, double curvatura) {
    List<double[]> primeiro = trajetoCurvo(de, hub, curvatura);
    List<double[]> segundo = trajetoCurvo(hub, para, -curvatura);
    List<double[]> unido = new ArrayList<>(primeiro);
    unido.addAll(segundo.subList(1, segundo.size()));
    return unido;
  }

  public static double arredondar1(double n) {
    return Math.round(n * 10.0) / 10.0;
  }

  private static double paraRadianos(double graus) {
    return (graus * Math.PI) / 180;
  }
}
