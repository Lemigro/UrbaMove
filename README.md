# UrbaMove

Plataforma de mobilidade urbana alinhada à Agenda 2030 (ODS 11, 13 e 3, com apoio 7, 9 e 10). Área de atuação: **Recife, Olinda e Jaboatão dos Guararapes**.

O projeto está separado em dois pacotes:

- `frontend` — React + Vite (interface)
- `backend` — Spring Boot MVC (catálogo, rotas e painel da semana)

## Como rodar

O Java padrão da máquina pode continuar 8. Neste projeto o workspace e os scripts usam o JDK 21 já instalado em `C:\Program Files\Java\jdk-21`, sem alterar o `JAVA_HOME` do sistema. O Maven do sistema (3.3.9) é antigo demais; use o Maven Wrapper (`mvnw`) do `backend`.

Dois terminais Git Bash:

```bash
cd backend
./iniciar.sh
```

```bash
cd frontend
./iniciar.sh
```

Na primeira execução o wrapper baixa o Maven 3.9.9 (fica em `%USERPROFILE%\.m2\wrapper`).

O backend sobe em `http://127.0.0.1:3333`. O Vite (em geral `http://localhost:5173`) encaminha `/api` para essa porta.

As camadas do mapa (ciclovias, metrô e ônibus) são GeoJSON do OpenStreetMap em `backend/src/main/resources/mapas/`, cobrindo Recife, Olinda e Jaboatão dos Guararapes. Para atualizar o recorte: `node backend/scripts/baixar-osm.mjs`.

## Google Routes (opcional)

A chave fica **só no backend**. O mapa continua no OpenStreetMap; o Google entra só para distância, tempo e o traçado da via.

1. Crie um projeto no [Google Cloud Console](https://console.cloud.google.com/).
2. Ative a **Routes API**.
3. Gere uma chave e restrinja-a ao IP da máquina / à API Routes.
4. Copie o exemplo e cole a chave:

```bash
cd backend
copy .env.example .env
```

No `.env`:

```
GOOGLE_MAPS_API_KEY=sua_chave
```

Reinicie o backend. Sem chave, o app estima o percurso no servidor. CO₂, custo e selos ODS continuam calculados pelo UrbaMove.

## Supabase (perfil e viagens)

Sem banco, o painel da semana grava em `backend/dados-locais/perfil.json`. Com Supabase, passa a usar Postgres.

1. Crie um projeto em [supabase.com](https://supabase.com/).
2. Abra **SQL Editor**, cole o conteúdo de `backend/supabase/schema.sql` e rode.
3. No topo do projeto, clique em **Connect** (não fica em Settings).
4. Tipo **ORMs** ou **Connection string**. Método **Session pooler** (porta **5432**, host `*.pooler.supabase.com`).
5. Copie a URI e troque `[YOUR-PASSWORD]` pela senha do banco (a que você definiu ao criar o projeto; dá para resetar em **Project Settings → Database**).
6. No `backend/.env`:

```
SUPABASE_DB_URL=postgresql://postgres.SEU_REF:SUA_SENHA@aws-0-sa-east-1.pooler.supabase.com:5432/postgres
```

Se a URI já tiver usuário e senha, `SUPABASE_DB_USER` e `SUPABASE_DB_PASSWORD` podem ficar vazios. Reinicie `./iniciar.sh`. No log deve aparecer `perfil no Supabase`.

## API

| Método | Caminho | Função |
| --- | --- | --- |
| GET | `/api/saude` | Confirma que o servidor está no ar |
| GET | `/api/catalogo` | Cidade, ODS, camadas e fatores |
| GET | `/api/lugares?q=` | Busca de endereço (Nominatim) |
| GET | `/api/ponto?lat&lng` | Identifica o ponto clicado no mapa |
| POST | `/api/rotas` | Compara modos (`origem`, `destino`, `sustentavelPrimeiro`) |
| GET | `/api/impacto` | Perfil e estatísticas da semana |
| PATCH | `/api/perfil` | Nome, e-mail e/ou meta semanal (`nome`, `email`, `metaSemanalKg`) |
| POST | `/api/viagens` | Salva uma viagem (`origem`, `destino`, `modal`) |
| PATCH | `/api/viagens/{id}` | Atualiza origem e destino da viagem |
| DELETE | `/api/viagens/{id}` | Remove a viagem |

A tela inicial pede nome e e-mail. O backend identifica o perfil pelo e-mail (`X-Perfil-Email`). As viagens ficam no **Supabase** quando `SUPABASE_DB_URL` está no `.env`; senão, em `backend/dados-locais/`.

## Funcionalidades

- Planejar viagem e comparar a pé, bicicleta, coletivo e carro
- Em Recife, despriorizar a pé e a bicicleta em bairros com histórico elevado de sinistros
- Mapa com ciclovias, metrô e paradas da região
- Painel da semana com CO₂ evitado
- Páginas de ODS e metodologia
