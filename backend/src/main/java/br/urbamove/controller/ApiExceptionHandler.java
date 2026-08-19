package br.urbamove.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import br.urbamove.model.ErroResposta;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ErroResposta> api(ApiException erro) {
    return ResponseEntity.status(erro.getStatus()).body(new ErroResposta(erro.getMessage()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErroResposta> argumento(IllegalArgumentException erro) {
    return ResponseEntity.badRequest().body(new ErroResposta(erro.getMessage()));
  }

  @ExceptionHandler({
      HttpMessageNotReadableException.class,
      MissingServletRequestParameterException.class,
      MethodArgumentTypeMismatchException.class
  })
  public ResponseEntity<ErroResposta> pedidoInvalido() {
    return ResponseEntity.badRequest().body(new ErroResposta("Pedido inválido."));
  }
}
