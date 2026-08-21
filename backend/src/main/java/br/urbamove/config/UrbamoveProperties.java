package br.urbamove.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "urbamove")
public class UrbamoveProperties {

  private String googleApiKey = "";
  private String dadosLocais = "./dados-locais";
  private String databaseUrl = "";
  private String databaseUser = "";
  private String databasePassword = "";
  private String corsOrigins = "http://localhost:5173,http://127.0.0.1:5173";

  public String getGoogleApiKey() {
    return googleApiKey;
  }

  public void setGoogleApiKey(String googleApiKey) {
    this.googleApiKey = googleApiKey == null ? "" : googleApiKey.trim();
  }

  public String getDadosLocais() {
    return dadosLocais;
  }

  public void setDadosLocais(String dadosLocais) {
    this.dadosLocais = dadosLocais;
  }

  public String getDatabaseUrl() {
    return databaseUrl == null ? "" : databaseUrl.trim();
  }

  public void setDatabaseUrl(String databaseUrl) {
    this.databaseUrl = databaseUrl == null ? "" : databaseUrl.trim();
  }

  public String getDatabaseUser() {
    return databaseUser == null ? "" : databaseUser.trim();
  }

  public void setDatabaseUser(String databaseUser) {
    this.databaseUser = databaseUser == null ? "" : databaseUser.trim();
  }

  public String getDatabasePassword() {
    return databasePassword == null ? "" : databasePassword;
  }

  public void setDatabasePassword(String databasePassword) {
    this.databasePassword = databasePassword == null ? "" : databasePassword;
  }

  public String getCorsOrigins() {
    return corsOrigins == null ? "" : corsOrigins.trim();
  }

  public void setCorsOrigins(String corsOrigins) {
    this.corsOrigins = corsOrigins == null ? "" : corsOrigins.trim();
  }

  public String[] origensCors() {
    if (getCorsOrigins().isBlank()) {
      return new String[] {"http://localhost:5173", "http://127.0.0.1:5173"};
    }
    return java.util.Arrays.stream(getCorsOrigins().split(","))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .toArray(String[]::new);
  }

  public boolean googleHabilitado() {
    return !getGoogleApiKey().isBlank();
  }

  public boolean bancoHabilitado() {
    return !getDatabaseUrl().isBlank();
  }
}
