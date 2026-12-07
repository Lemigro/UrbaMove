# UrbaMove

Plataforma de mobilidade urbana sustentável alinhada à Agenda 2030 (ODS 11, 13 e 3, com apoio 7, 9 e 10). Escopo acadêmico (APCA): corredor **Alto da Sé (Olinda) → Igreja da Piedade**, com Dijkstra/A* no grafo do trecho, baldeações a pé/ônibus e integração metrô-ônibus nos Terminais Integrados.

**Produção:** [https://urba-move.vercel.app](https://urba-move.vercel.app)

## Estrutura

| Pacote | Stack | Função |
| --- | --- | --- |
| `frontend` | React 19 + Vite + TypeScript | Interface, mapa (Leaflet), rotas SPA |
| `backend` | Spring Boot 3.4 + Java 21 | API REST, cálculo de rotas, perfil e viagens |

Infraestrutura em produção:

- **Vercel** — frontend estático
- **Render** — API Spring (Docker)
- **Supabase** — Postgres (perfil e viagens)

## Como rodar localmente

O Java padrão da máquina pode continuar 8. Neste projeto o workspace e os scripts usam o JDK 21 em `C:\Program Files\Java\jdk-21`, sem alterar o `JAVA_HOME` do sistema. O Maven do sistema (3.3.9) é antigo demais; use o Maven Wrapper (`mvnw`) do `backend`.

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

- Backend: `http://127.0.0.1:3333`
- Frontend: `http://localhost:5173` (proxy `/api` → backend via `frontend/vite.config.ts`)

As camadas do mapa (ciclovias, metrô e ônibus) são GeoJSON do OpenStreetMap em `backend/src/main/resources/mapas/`. Para atualizar o recorte: `node backend/scripts/baixar-osm.mjs`.

## Variáveis de ambiente (`backend/.env`)

Copie o exemplo:

```bash
cd backend
copy .env.example .env
```

| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `GOOGLE_MAPS_API_KEY` | Não | Routes API — distância, tempo e traçado real |
| `SUPABASE_DB_URL` | Não* | URI do Session pooler do Supabase |
| `SUPABASE_DB_USER` | Não | Só se a URI não trouxer usuário |
| `SUPABASE_DB_PASSWORD` | Não | Só se a URI não trouxer senha |
| `CORS_ORIGINS` | Não | Origens permitidas, separadas por vírgula |

\* Sem Supabase, perfil e viagens ficam em `backend/dados-locais/perfil.json` (ignorado pelo Git).

**Nunca commite** `backend/.env`.

### Mapa (frontend, opcional)

```bash
cd frontend
copy .env.example .env
```

| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `VITE_CARTO_API_KEY` | Não | Basemap CARTO Voyager; sem chave usa OpenStreetMap |

Peça a chave em [carto.com/basemaps/apikey](https://carto.com/basemaps/apikey/). Reinicie o Vite após editar o `.env`. No Vercel, cadastre a mesma variável e faça redeploy.

**Nunca commite** `frontend/.env`.

### Google Routes (opcional)

A chave fica **só no backend**. O fundo do mapa usa CARTO (com chave) ou OpenStreetMap; o Google entra só para distância, tempo e o traçado da via.

1. Crie um projeto no [Google Cloud Console](https://console.cloud.google.com/).
2. Ative a **Routes API**.
3. Gere uma chave e restrinja-a ao IP/serviço do backend.
4. Cole em `GOOGLE_MAPS_API_KEY` no `.env`.

Sem chave, o app estima o percurso no servidor. CO₂, custo e selos ODS continuam calculados pelo UrbaMove.

### Supabase (perfil e viagens)

1. Crie um projeto em [supabase.com](https://supabase.com/).
2. **SQL Editor** → rode o conteúdo de `backend/supabase/schema.sql`.
3. **Connect** → Session pooler (porta **5432**) → copie a URI.
4. Cole em `SUPABASE_DB_URL` no `.env`.

Reinicie o backend. No log deve aparecer algo como `perfil no Supabase`.

### CORS

Em desenvolvimento, o padrão já inclui `http://localhost:5173` e `http://127.0.0.1:5173`.

Em produção, inclua a URL da Vercel:

```
CORS_ORIGINS=http://localhost:5173,http://127.0.0.1:5173,https://urba-move.vercel.app
```

## Deploy

### Backend (Render)

1. **Web Service** → repo GitHub → **Language: Docker**
2. **Root Directory:** `backend`
3. **Environment:** mesmas variáveis do `.env` (sem definir `PORT` — o Render injeta)
4. Deploy e teste: `https://SEU-SERVICO.onrender.com/api/saude`

O `backend/Dockerfile` usa JDK 21 e expõe a porta via `${PORT:3333}`.

### Frontend (Vercel)

1. Importe o repo → **Root Directory:** `frontend`
2. Build: `npm run build` · Output: `dist`
3. O `frontend/vercel.json` encaminha `/api/*` para a API no Render e trata rotas do React Router.

Se a URL da API mudar, atualize o `destination` em `frontend/vercel.json`.

## CI (GitHub Actions)

Workflow em `.github/workflows/ci.yml`:

| Job | O que roda |
| --- | --- |
| **Spring** | `./mvnw -B -DskipTests package` (Java 21) |
| **Vite** | `npm ci` → `npm run lint` → `npm run build` |

Dispara em `push` e `pull_request` na branch `main`. O resultado aparece na aba **Actions** e nos checks do PR (não bloqueia merge por padrão).

## Identidade e acesso

- Rota `/entrar` — formulário de nome e e-mail
- Identidade salva no `localStorage` do navegador
- O backend identifica o perfil pelo header `X-Perfil-Email`

Isso é adequado para **demo/projeto acadêmico**. Não substitui autenticação real (JWT, OAuth, Supabase Auth).

## Marca

Assets em `frontend/public/`:

- `logo-icone.svg` — ícone vetorial (sidebar, favicon, login)
- `logo-icone.png` / `favicon.png` — raster
- Tipografia da marca na tela de entrada: **Urba** (azul) + **Move** (verde)

## API

| Método | Caminho | Função |
| --- | --- | --- |
| GET | `/api/saude` | Confirma que o servidor está no ar |
| GET | `/api/catalogo` | Cidade, ODS, camadas e fatores |
| GET | `/api/lugares?q=` | Busca de endereço (Nominatim) |
| GET | `/api/ponto?lat&lng` | Identifica o ponto clicado no mapa |
| POST | `/api/rotas` | Compara modos (`origem`, `destino`, `horario`, `clima`, `preferencia`) |
| GET | `/api/clima?lat&lng` | Clima atual via Open-Meteo (`seco` / `chuva` / `calor`) |
| GET | `/api/impacto` | Perfil e estatísticas da semana |
| PATCH | `/api/perfil` | Nome, e-mail e/ou meta semanal |
| POST | `/api/viagens` | Salva uma viagem |
| PATCH | `/api/viagens/{id}` | Atualiza origem e destino da viagem |
| DELETE | `/api/viagens/{id}` | Remove a viagem |

## Funcionalidades

- Entrada com nome e e-mail
- Planejar viagem e comparar a pé, bicicleta, ônibus, BRT, metrô, app, carro elétrico e carro
- Controles de **horário** (manhã / tarde / noite), **clima** (seco / chuva / calor) e **preferência** (sustentável / rápido / barato) com pesos explícitos
- Botão **Usar clima atual** (`GET /api/clima`, Open-Meteo)
- Em Recife, despriorizar a pé e a bicicleta em bairros com histórico elevado de sinistros
- Mapa com ciclovias, metrô e paradas da região
- Painel da semana com CO₂ evitado (baseline = carro a combustão)
- Páginas de ODS e metodologia (fórmulas, pesos e variáveis de contexto)

## Metodologia (resumo)

- **Escopo APCA:** corredor **Alto da Sé (Olinda) → Igreja da Piedade** (grafo próprio com 14 vértices e 21 arestas + Dijkstra; A* para métrica de expansão; custo com indicadores dos ODS 9 e 11; grafos em camadas para as baldeações; experimento em `backend/target/experimento.csv` ao rodar os testes)
- **CO₂ (g)** = km × fator do modal (catálogo: pe/bike/ônibus/BRT/metrô/app/elétrico/carro)
- **Carro elétrico:** ~50 g/km (rede BR) e ~R$ 0,15/km de energia; assume carga em casa/destino
- **Tempo (min)** = tempo base × fator de horário × fator de clima
- **Horário:** manhã, tarde ou noite (motor vs. transporte público com fatores distintos)
- **Clima:** seco, chuva ou calor (chuva/calor penalizam modos ativos)
- **Preferência (pesos):** score = w_t·tempo + w_c·custo + w_e·CO₂ + w_r·risco
  - sustentável: 0,15 / 0,15 / 0,45 / 0,25
  - rápido: 0,55 / 0,15 / 0,15 / 0,15
  - barato: 0,15 / 0,55 / 0,15 / 0,15
- Pontos fora do corredor são rejeitados; atalho no planejador fixa Sé → Piedade
- Detalhes na página **Metodologia** do app e em `backend/docs/UrbaMove-Documentacao.pdf`

## Documentação adicional

- Documentação do desenvolvimento e guia de acesso: entregues em PDF, anexos ao artigo
- `backend/docs/EscopodoProjetoAPCA_2026_2.pdf` — modelo de escopo do professor
- `backend/docs/gerar-documentacao.py` — script para regerar o PDF
- `backend/supabase/schema.sql` — DDL das tabelas `perfil` e `viagens`
