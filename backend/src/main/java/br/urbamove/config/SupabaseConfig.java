package br.urbamove.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

@Configuration
@EnableTransactionManagement
@ConditionalOnExpression("T(org.springframework.util.StringUtils).hasText('${urbamove.database-url:}')")
public class SupabaseConfig {

  @Bean
  DataSource dataSource(UrbamoveProperties propriedades) {
    ParsedJdbc parsed = parse(propriedades);
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(parsed.url());
    config.setUsername(parsed.user());
    config.setPassword(parsed.password());
    config.setMaximumPoolSize(5);
    config.setPoolName("urbamove-supabase");
    if (parsed.url().contains(":6543")) {
      config.addDataSourceProperty("prepareThreshold", "0");
    }
    return new HikariDataSource(config);
  }

  @Bean
  JdbcTemplate jdbcTemplate(DataSource dataSource) {
    return new JdbcTemplate(dataSource);
  }

  @Bean
  PlatformTransactionManager transactionManager(DataSource dataSource) {
    return new DataSourceTransactionManager(dataSource);
  }

  static ParsedJdbc parse(UrbamoveProperties propriedades) {
    String bruto = propriedades.getDatabaseUrl().trim();
    String user = propriedades.getDatabaseUser();
    String password = propriedades.getDatabasePassword();

    String semJdbc = bruto.startsWith("jdbc:") ? bruto.substring("jdbc:".length()) : bruto;
    if (semJdbc.startsWith("postgres://") || semJdbc.startsWith("postgresql://")) {
      URI uri = URI.create(semJdbc.replaceFirst("^postgres(ql)?://", "http://"));
      int porta = uri.getPort() > 0 ? uri.getPort() : 5432;
      String path = uri.getPath() == null || uri.getPath().isBlank() ? "/postgres" : uri.getPath();
      String jdbc = "jdbc:postgresql://" + uri.getHost() + ":" + porta + path;
      String query = uri.getQuery();
      if (query == null || query.isBlank()) {
        jdbc += "?sslmode=require";
      } else {
        jdbc += "?" + query;
        if (!query.contains("sslmode=")) {
          jdbc += "&sslmode=require";
        }
      }
      if (uri.getUserInfo() != null) {
        String[] partes = uri.getUserInfo().split(":", 2);
        if (user == null || user.isBlank()) {
          user = decode(partes[0]);
        }
        if ((password == null || password.isBlank()) && partes.length > 1) {
          password = decode(partes[1]);
        }
      }
      return new ParsedJdbc(jdbc, user == null ? "" : user, password == null ? "" : password);
    }

    String jdbc = bruto.startsWith("jdbc:") ? bruto : "jdbc:postgresql://" + bruto;
    if (!jdbc.contains("sslmode=")) {
      jdbc += jdbc.contains("?") ? "&sslmode=require" : "?sslmode=require";
    }
    return new ParsedJdbc(jdbc, user == null ? "" : user, password == null ? "" : password);
  }

  private static String decode(String valor) {
    return URLDecoder.decode(valor, StandardCharsets.UTF_8);
  }

  record ParsedJdbc(String url, String user, String password) {}
}
