package br.urbamove.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import br.urbamove.model.Perfil;
import br.urbamove.model.ViagemSalva;

@Repository
@ConditionalOnBean(JdbcTemplate.class)
public class JdbcPerfilRepository implements PerfilRepository {

  private static final RowMapper<ViagemSalva> VIAGEM = (rs, rowNum) -> new ViagemSalva(
      rs.getObject("id", UUID.class).toString(),
      rs.getTimestamp("em").toInstant().toString(),
      rs.getString("origem_nome"),
      rs.getString("destino_nome"),
      rs.getString("origem_id"),
      rs.getString("destino_id"),
      rs.getString("modal"),
      rs.getDouble("km"),
      rs.getInt("co2g"),
      rs.getInt("co2_carro_g"),
      rs.getInt("calorias"),
      rs.getDouble("custo_brl")
  );

  private final JdbcTemplate jdbc;

  public JdbcPerfilRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Perfil ler(String perfilId) {
    garantirPerfil(perfilId);
    return montar(perfilId);
  }

  @Override
  public Perfil definirIdentidade(String perfilId, String nome, String email) {
    garantirPerfil(perfilId);
    jdbc.update(
        "update perfil set nome = ?, email = ?, atualizado_em = now() where id = ?",
        nome,
        email,
        perfilId
    );
    return montar(perfilId);
  }

  @Override
  @Transactional
  public Perfil salvarViagem(String perfilId, ViagemSalva viagem) {
    garantirPerfil(perfilId);
    Instant quando = parseInstant(viagem.em());
    jdbc.update(
        """
        insert into viagens (
          id, perfil_id, em, origem_nome, destino_nome, origem_id, destino_id,
          modal, km, co2g, co2_carro_g, calorias, custo_brl
        ) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        UUID.fromString(viagem.id()),
        perfilId,
        Timestamp.from(quando),
        viagem.origemNome(),
        viagem.destinoNome(),
        viagem.origemId(),
        viagem.destinoId(),
        viagem.modal(),
        viagem.km(),
        viagem.co2g(),
        viagem.co2CarroG(),
        viagem.calorias(),
        viagem.custoBrl()
    );
    jdbc.update(
        """
        delete from viagens v
         using (
           select id from viagens
            where perfil_id = ?
            order by em desc
            offset 80
         ) velhas
         where v.id = velhas.id
        """,
        perfilId
    );
    return montar(perfilId);
  }

  @Override
  public Perfil editarViagem(String perfilId, String viagemId, String origemNome, String destinoNome) {
    garantirPerfil(perfilId);
    int n = jdbc.update(
        "update viagens set origem_nome = ?, destino_nome = ? where id = ? and perfil_id = ?",
        origemNome,
        destinoNome,
        UUID.fromString(viagemId),
        perfilId
    );
    if (n == 0) {
      throw new IllegalArgumentException("Viagem não encontrada.");
    }
    return montar(perfilId);
  }

  @Override
  public Perfil removerViagem(String perfilId, String viagemId) {
    garantirPerfil(perfilId);
    int n = jdbc.update(
        "delete from viagens where id = ? and perfil_id = ?",
        UUID.fromString(viagemId),
        perfilId
    );
    if (n == 0) {
      throw new IllegalArgumentException("Viagem não encontrada.");
    }
    return montar(perfilId);
  }

  @Override
  public Perfil definirMetaSemanalKg(String perfilId, double kg) {
    garantirPerfil(perfilId);
    jdbc.update(
        "update perfil set meta_semanal_kg = ?, atualizado_em = now() where id = ?",
        kg,
        perfilId
    );
    return montar(perfilId);
  }

  private Perfil montar(String perfilId) {
    List<Perfil> cabeca = jdbc.query(
        "select nome, email, meta_semanal_kg from perfil where id = ?",
        (rs, rowNum) -> {
          Double meta = rs.getDouble("meta_semanal_kg");
          if (rs.wasNull() || meta == null || meta <= 0) {
            meta = 4.0;
          }
          return new Perfil(rs.getString("nome"), rs.getString("email"), meta, List.of());
        },
        perfilId
    );
    if (cabeca.isEmpty()) {
      return Perfil.vazio();
    }
    List<ViagemSalva> viagens = jdbc.query(
        """
        select id, em, origem_nome, destino_nome, origem_id, destino_id,
               modal, km, co2g, co2_carro_g, calorias, custo_brl
          from viagens
         where perfil_id = ?
         order by em desc
         limit 80
        """,
        VIAGEM,
        perfilId
    );
    Perfil base = cabeca.get(0);
    return new Perfil(base.nome(), base.email(), base.metaSemanalKg(), List.copyOf(viagens));
  }

  private void garantirPerfil(String perfilId) {
    jdbc.update(
        "insert into perfil (id, meta_semanal_kg) values (?, 4) on conflict (id) do nothing",
        perfilId
    );
  }

  private static Instant parseInstant(String valor) {
    if (valor == null || valor.isBlank()) {
      return Instant.now();
    }
    return Instant.parse(valor);
  }
}
