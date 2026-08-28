"""Gera UrbaMove-Documentacao.pdf com base no escopo APCA e no estado atual do projeto."""

from pathlib import Path

from fpdf import FPDF

OUT = Path(__file__).resolve().parent / "UrbaMove-Documentacao.pdf"
FONT = "DejaVu"


class Doc(FPDF):
    def header(self):
        if self.page_no() > 1:
            self.set_font(FONT, "I", 9)
            self.set_text_color(90, 90, 90)
            self.cell(0, 8, "UrbaMove — Documentação do Projeto", align="R", new_x="LMARGIN", new_y="NEXT")
            self.ln(2)

    def footer(self):
        self.set_y(-15)
        self.set_font(FONT, "I", 9)
        self.set_text_color(90, 90, 90)
        self.cell(0, 10, f"Página {self.page_no()}", align="C")

    def titulo(self, texto: str):
        self.set_font(FONT, "B", 16)
        self.set_text_color(18, 58, 99)
        self.multi_cell(0, 9, texto)
        self.ln(4)

    def secao(self, texto: str):
        self.ln(3)
        self.set_font(FONT, "B", 13)
        self.set_text_color(14, 143, 134)
        self.multi_cell(0, 8, texto)
        self.ln(2)

    def subsecao(self, texto: str):
        self.ln(2)
        self.set_font(FONT, "B", 11)
        self.set_text_color(18, 58, 99)
        self.multi_cell(0, 7, texto)
        self.ln(1)

    def paragrafo(self, texto: str):
        self.set_font(FONT, "", 11)
        self.set_text_color(30, 32, 51)
        self.multi_cell(0, 6, texto)
        self.ln(2)

    def item(self, texto: str):
        self.set_font(FONT, "", 11)
        self.set_text_color(30, 32, 51)
        self.multi_cell(0, 6, f"• {texto}")
        self.ln(1)


def font_paths() -> tuple[str, str, str]:
    arial = Path(r"C:\Windows\Fonts\arial.ttf")
    if arial.exists():
        bold = Path(r"C:\Windows\Fonts\arialbd.ttf")
        italic = Path(r"C:\Windows\Fonts\ariali.ttf")
        return str(arial), str(bold if bold.exists() else arial), str(italic if italic.exists() else arial)
    calibri = Path(r"C:\Windows\Fonts\calibri.ttf")
    if calibri.exists():
        return str(calibri), str(calibri), str(calibri)
    raise FileNotFoundError("Nenhuma fonte TTF encontrada para gerar o PDF.")


def main() -> None:
    pdf = Doc()
    pdf.set_auto_page_break(auto=True, margin=20)
    pdf.add_page()

    regular, bold, italic = font_paths()
    pdf.add_font(FONT, "", regular)
    pdf.add_font(FONT, "B", bold)
    pdf.add_font(FONT, "I", italic)

    pdf.titulo(
        "UrbaMove\nMobilidade Urbana Sustentável na Região Metropolitana do Recife"
    )
    pdf.set_font(FONT, "", 11)
    pdf.set_text_color(90, 90, 90)
    pdf.multi_cell(
        0,
        6,
        "Análise, Projeto e Complexidade de Algoritmos — APCA 2026.2\n"
        "Aplicação web: https://urba-move.vercel.app",
    )
    pdf.ln(6)

    pdf.secao("1. Introdução")
    pdf.paragrafo(
        "A mobilidade urbana é um dos desafios mais complexos das grandes cidades "
        "contemporâneas. Na Região Metropolitana do Recife (RMR), composta por Recife, "
        "Olinda e Jaboatão dos Guararapes, o deslocamento diário envolve múltiplos modais — "
        "a pé, bicicleta, transporte coletivo e automóvel — com impactos distintos em tempo, "
        "custo, emissões de CO2, saúde e segurança viária."
    )
    pdf.paragrafo(
        "O UrbaMove é uma plataforma web desenvolvida como resposta prática ao escopo "
        "acadêmico de otimização de rotas multimodais. A aplicação permite que o usuário "
        "informe origem e destino, compare alternativas de deslocamento lado a lado e "
        "visualize o efeito de cada escolha nas metas 11, 13 e 3 da Agenda 2030, com "
        "apoio às metas 7, 9 e 10. O sistema foi implantado em produção com frontend na "
        "Vercel, API Spring Boot no Render e persistência de perfil e viagens no Supabase."
    )

    pdf.secao("2. Justificativa")
    pdf.paragrafo(
        "A crescente urbanização e a concentração de atividades em centros urbanos "
        "aumentam a demanda por transporte, gerando congestionamento, poluição e perda de "
        "qualidade de vida. Soluções que tornem visíveis trade-offs entre modais — tempo, "
        "custo, CO2 e risco — auxiliam a tomada de decisão informada e favorecem modais "
        "mais sustentáveis."
    )
    pdf.paragrafo(
        "O projeto justifica-se pela aplicação de conhecimentos de análise de algoritmos, "
        "engenharia de software e ciência de dados a um problema real da RMR. Em vez de "
        "limitar-se a um algoritmo teórico isolado, o UrbaMove integra geolocalização, "
        "fatores de emissão, camadas cartográficas do OpenStreetMap, dados de risco viário "
        "de Recife e, opcionalmente, a Google Routes API para traçado e tempo reais."
    )

    pdf.secao("3. Objetivos")
    pdf.subsecao("3.1. Objetivo Geral")
    pdf.paragrafo(
        "Desenvolver uma aplicação web que compare rotas multimodais na RMR com base em "
        "múltiplos critérios — tempo, custo, CO2, calorias e alinhamento aos ODS — "
        "permitindo ao usuário planejar deslocamentos e acompanhar o impacto semanal."
    )
    pdf.subsecao("3.2. Objetivos Específicos")
    pdf.item(
        "Modelar a comparação entre os modais a pé, bicicleta, coletivo e carro para "
        "qualquer par origem–destino dentro da RMR."
    )
    pdf.item(
        "Integrar dados geográficos locais: ciclovias, metrô, paradas de ônibus (GeoJSON/OSM) "
        "e histórico de sinistros por bairro em Recife."
    )
    pdf.item(
        "Calcular indicadores de impacto (CO2, calorias, custo) a partir de fatores "
        "documentados e exibir selos ODS por modal."
    )
    pdf.item(
        "Implementar arquitetura cliente–servidor (React + Spring Boot) com API REST, "
        "persistência em Postgres (Supabase) e implantação em nuvem."
    )
    pdf.item(
        "Disponibilizar metodologia transparente ao usuário (página de transparência) "
        "e pipeline de integração contínua no GitHub Actions."
    )

    pdf.add_page()
    pdf.secao("4. Metodologia")
    pdf.paragrafo(
        "O desenvolvimento seguiu quatro etapas principais, alinhadas ao escopo do "
        "projeto acadêmico:"
    )
    pdf.subsecao("Etapa 1 — Levantamento e dados")
    pdf.paragrafo(
        "Revisão de literatura sobre rotas multimodais e fatores de emissão. Coleta de "
        "dados abertos: OpenStreetMap (camadas de ciclovia, metrô e ônibus), Nominatim "
        "(geocodificação) e base de risco viário da CTTU/Recife agregada por bairro."
    )
    pdf.subsecao("Etapa 2 — Modelagem e implementação")
    pdf.paragrafo(
        "Modelagem da distância via Haversine ajustada por fator de rede por modal. "
        "Traçado curvo simulado no servidor quando a Google Routes API não está "
        "configurada; uso da API quando disponível. Ordenação multiobjetivo por "
        "sustentabilidade: risco viário, CO2 e tempo."
    )
    pdf.subsecao("Etapa 3 — Interface e validação")
    pdf.paragrafo(
        "Protótipo iterativo em React: planejamento de viagem, mapa interativo (Leaflet), "
        "painel de impacto semanal, páginas de ODS e metodologia. Testes manuais e CI "
        "automatizado (lint + build + compilação Maven)."
    )
    pdf.subsecao("Etapa 4 — Implantação e documentação")
    pdf.paragrafo(
        "Deploy do frontend (Vercel), backend (Render/Docker) e banco (Supabase). "
        "Documentação técnica, README e presente relatório."
    )

    pdf.secao("5. Arquitetura e Tecnologias")
    pdf.paragrafo(
        "O sistema é dividido em frontend e backend, comunicando-se por HTTP/JSON:"
    )
    pdf.item("Frontend: React 19, TypeScript, Vite, React Router, Leaflet, Lucide.")
    pdf.item("Backend: Spring Boot 3.4, Java 21, Maven Wrapper, JDBC/Postgres.")
    pdf.item("Banco: Supabase (PostgreSQL) — tabelas perfil e viagens.")
    pdf.item("Mapas: OpenStreetMap + GeoJSON em backend/src/main/resources/mapas/.")
    pdf.item("Rotas (opcional): Google Routes API — chave apenas no servidor.")
    pdf.item("Produção: Vercel (SPA) + Render (Docker) + proxy /api via vercel.json.")
    pdf.item("CI: GitHub Actions — jobs Spring (mvnw package) e Vite (lint + build).")
    pdf.ln(2)
    pdf.paragrafo(
        "Fluxo: o navegador chama /api/* (proxy para Render); a API valida entrada, "
        "consulta Nominatim/Google, calcula rotas comparadas e persiste viagens "
        "identificadas pelo e-mail do usuário (header X-Perfil-Email)."
    )

    pdf.secao("6. Estado Atual e Funcionalidades")
    pdf.paragrafo(
        "O UrbaMove está em produção em https://urba-move.vercel.app, com API no Render "
        "e persistência no Supabase. Já entregue:"
    )
    pdf.item("Entrada com nome e e-mail (/entrar).")
    pdf.item(
        "Planejar viagem: busca de endereço, clique no mapa, comparação de 8 modais "
        "(a pé, bicicleta, ônibus, BRT, metrô, app, carro elétrico e carro), com horário, clima e "
        "preferência ponderada (tempo, custo, CO₂, risco)."
    )
    pdf.item(
        "Ordenação multiobjetivo com pesos explícitos por preferência; risco viário "
        "em Recife entra no score; pe/bike sofrem mais sob chuva/calor."
    )
    pdf.item("Explorar: camadas de ciclovias, metrô e ônibus na RMR.")
    pdf.item("Impacto: painel semanal de CO2 evitado, meta configurável, histórico de viagens.")
    pdf.item("ODS e Metodologia: metas 11, 13, 3, 7, 9 e 10; fórmulas e tabelas de fatores.")
    pdf.item("CI (GitHub Actions), Docker no Render, logo e identidade visual.")
    pdf.paragrafo(
        "Próximo passo acadêmico previsto (ainda não implementado): Dijkstra/A* explícitos "
        "sobre grafo multimodal e integração com tráfego/clima em tempo real."
    )

    pdf.add_page()
    pdf.secao("7. Modelo de Dados e API")
    pdf.subsecao("7.1. Persistência (Supabase)")
    pdf.paragrafo(
        "Tabela perfil: id (e-mail normalizado), nome, e-mail, meta_semanal_kg, "
        "atualizado_em. Tabela viagens: id (UUID), perfil_id, em, origem/destino, modal, "
        "km, co2g, co2_carro_g, calorias, custo_brl. Sem Supabase, fallback em arquivo "
        "local (desenvolvimento)."
    )
    pdf.subsecao("7.2. Endpoints principais")
    pdf.item("GET /api/saude — status da API.")
    pdf.item("GET /api/catalogo — cidade, ODS, camadas, fatores.")
    pdf.item("GET /api/lugares?q= — busca Nominatim.")
    pdf.item(
        "POST /api/rotas — compara 8 modais (origem, destino, horario, clima, preferencia)."
    )
    pdf.item("GET /api/clima?lat&lng — clima atual (Open-Meteo): seco, chuva ou calor.")
    pdf.item("GET /api/impacto — perfil e estatísticas da semana.")
    pdf.item("PATCH /api/perfil — nome, e-mail ou meta semanal.")
    pdf.item("POST/PATCH/DELETE /api/viagens — CRUD de viagens.")

    pdf.secao("8. Variáveis e Fatores de Cálculo")
    pdf.subsecao("8.1. Variáveis já utilizadas")
    pdf.paragrafo(
        "Emissão de CO2 (g) = distância (km) × fator do modal (gCO2e/km-passageiro). "
        "Distância = Haversine × fator de rede, ou traçado da Google Routes API."
    )
    pdf.item(
        "CO2 (g/km): pe 0 | bike 0 | ônibus 89 | BRT 70 | metrô 45 | app 171 | "
        "elétrico 50 | carro 171."
    )
    pdf.item(
        "Calorias/km: pe 55 | bike 32 | ônibus 8 | BRT 6 | metrô 5 | app/elétrico/carro 0."
    )
    pdf.item(
        "Custo: ônibus/BRT/metrô tarifa R$ 5; app R$ 7,50 + R$ 1,60/km; "
        "elétrico ~R$ 0,15/km (energia); carro R$ 8 + R$ 0,85/km; pe/bike R$ 0."
    )
    pdf.item(
        "Carro elétrico: assume carga em casa/destino; não modela eletroposto no trajeto "
        "(ODS 7.2 / 13.3)."
    )
    pdf.item("Fator de rede e velocidade base por modal no catálogo da API.")
    pdf.item("Risco viário (Recife): entra no score multiobjetivo para pe/bike.")
    pdf.item("Fonte do trajeto: google ou simulacao.")
    pdf.subsecao("8.2. Variáveis de contexto e pesos")
    pdf.paragrafo("Tempo final (min) = tempo base × fator horário × fator clima.")
    pdf.item(
        "Horário (manhã / tarde / noite): motor e transporte público usam tabelas "
        "distintas (ex.: tarde ×1,45 no motor e ×1,25 no coletivo)."
    )
    pdf.item(
        "Clima (seco / chuva / calor): chuva e calor elevam o tempo dos modos ativos; "
        "pode ser lido em tempo real via Open-Meteo (GET /api/clima)."
    )
    pdf.item(
        "Preferência com pesos (tempo / custo / CO₂ / risco): sustentável 0,15/0,15/0,45/0,25; "
        "rápido 0,55/0,15/0,15/0,15; barato 0,15/0,55/0,15/0,15. "
        "Score = soma peso × critério normalizado; menor score primeiro."
    )
    pdf.paragrafo(
        "Trechos citados em apresentações (ex.: Sé → Piedade no PDF do professor) são "
        "apenas exemplos de uso — o comparador aceita qualquer origem/destino na RMR. "
        "CO2 evitado na semana = soma de max(0, CO2_carro − CO2_modal)."
    )

    pdf.secao("9. Cronograma de Execução")
    pdf.paragrafo(
        "O cronograma abaixo reflete as etapas realizadas no semestre:"
    )
    pdf.set_font(FONT, "B", 10)
    pdf.set_fill_color(238, 242, 247)
    col_w = [70, 30, 30, 30, 30]
    headers = ["Etapa", "M1", "M2", "M3", "M4"]
    for i, h in enumerate(headers):
        pdf.cell(col_w[i], 8, h, border=1, fill=True, align="C")
    pdf.ln()
    rows = [
        ("Levantamento, dados OSM e escopo", "X", "X", "", ""),
        ("Backend Spring + comparador de rotas", "", "X", "X", ""),
        ("Frontend React + mapa + ODS", "", "X", "X", ""),
        ("Deploy, CI, variáveis e documentação", "", "", "X", "X"),
    ]
    pdf.set_font(FONT, "", 10)
    for row in rows:
        pdf.cell(col_w[0], 8, row[0], border=1)
        for i, mark in enumerate(row[1:], start=1):
            pdf.cell(col_w[i], 8, mark, border=1, align="C")
        pdf.ln()
    pdf.ln(4)

    pdf.secao("10. Referências")
    refs = [
        "[1] TomTom Traffic Index (2023). Recife Traffic. https://www.tomtom.com/traffic-index/recife-traffic/",
        "[2] Bast, H. et al. (2016). Route planning in transportation networks. Springer.",
        "[3] Liu, L., Mu, H., & Yang, J. (2017). Multi-modal shortest path in urban transit. Journal of Intelligent Manufacturing.",
        "[4] OpenStreetMap contributors. Dados cartográficos sob licença ODbL.",
        "[5] Nominatim Usage Policy — OpenStreetMap Foundation.",
        "[6] Google Routes API — Documentação Google Cloud.",
        "[7] Agenda 2030 — ONU. Objetivos de Desenvolvimento Sustentável.",
        "[8] CTTU Recife — dados de sinistros de trânsito (agregação por bairro).",
    ]
    for ref in refs:
        pdf.set_font(FONT, "", 10)
        pdf.multi_cell(0, 5, ref)
        pdf.ln(1)

    pdf.ln(6)
    pdf.set_font(FONT, "I", 10)
    pdf.set_text_color(90, 90, 90)
    pdf.multi_cell(
        0,
        5,
        "Repositório: github.com/Lemigro/UrbaMove\n"
        "Documento gerado automaticamente a partir do estado atual do projeto.",
    )

    pdf.output(str(OUT))
    print(f"Gerado: {OUT} ({OUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
