-- UrbaMove: rode isto no SQL Editor do Supabase (uma vez).
-- Painel: SQL Editor → New query → cole → Run.
-- Pode rodar de novo: os comandos são idempotentes.

create table if not exists perfil (
  id text primary key,
  nome text,
  email text,
  meta_semanal_kg numeric not null default 4,
  atualizado_em timestamptz not null default now()
);

alter table perfil add column if not exists nome text;
alter table perfil add column if not exists email text;

create table if not exists viagens (
  id uuid primary key,
  perfil_id text not null references perfil (id) on delete cascade,
  em timestamptz not null,
  origem_nome text,
  destino_nome text,
  origem_id text,
  destino_id text,
  modal text not null,
  km numeric not null,
  co2g integer not null,
  co2_carro_g integer not null,
  calorias integer not null,
  custo_brl numeric not null
);

create index if not exists viagens_perfil_em_idx on viagens (perfil_id, em desc);

insert into perfil (id, meta_semanal_kg)
values ('local', 4)
on conflict (id) do nothing;
