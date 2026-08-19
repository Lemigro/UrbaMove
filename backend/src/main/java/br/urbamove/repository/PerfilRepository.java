package br.urbamove.repository;

import br.urbamove.model.Perfil;
import br.urbamove.model.ViagemSalva;

public interface PerfilRepository {

  Perfil ler(String perfilId);

  Perfil definirIdentidade(String perfilId, String nome, String email);

  Perfil salvarViagem(String perfilId, ViagemSalva viagem);

  Perfil editarViagem(String perfilId, String viagemId, String origemNome, String destinoNome);

  Perfil removerViagem(String perfilId, String viagemId);

  Perfil definirMetaSemanalKg(String perfilId, double kg);
}
