package br.urbamove.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(UrbamoveProperties.class)
public class AppConfig {

  @Bean
  RestClient restClient(RestClient.Builder builder) {
    return builder.build();
  }

  @Bean
  ApplicationRunner avisoInicial(UrbamoveProperties propriedades) {
    return args -> {
      String rotas = propriedades.googleHabilitado()
          ? "Google Routes ligado"
          : "rotas em simulação";
      String banco = propriedades.bancoHabilitado()
          ? "perfil no Supabase"
          : "perfil em arquivo local";
      System.out.println("UrbaMove API em http://127.0.0.1:3333 · " + rotas + " · " + banco);
    };
  }
}
