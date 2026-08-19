package br.urbamove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ViagemSalva(
    String id,
    String em,
    String origemNome,
    String destinoNome,
    String origemId,
    String destinoId,
    String modal,
    double km,
    int co2g,
    int co2CarroG,
    int calorias,
    double custoBrl
) {}
