# UrbaMove - Atualiza ciclovias e pontos de ônibus via Overpass API (OpenStreetMap)
# Execute este script manualmente quando quiser dados mais recentes.
# Requer conexão com a internet. Não muda o metro.geojson (já atualizado).

$base = "$PSScriptRoot\backend\src\main\resources\mapas"
$overpass = "https://overpass.kumi.systems/api/interpreter"

function Buscar-OSM ($query, $arquivo) {
    Write-Host "Buscando $arquivo ..."
    $url = "$overpass`?data=$([uri]::EscapeDataString($query))"
    Add-Type -AssemblyName System.Net.Http
    $client = [System.Net.Http.HttpClient]::new()
    $client.DefaultRequestHeaders.Add("User-Agent", "UrbaMove/1.0 projeto-academico")
    $client.Timeout = [TimeSpan]::FromSeconds(120)
    try {
        $resp = $client.GetAsync($url).Result
        if (-not $resp.IsSuccessStatusCode) {
            Write-Warning "Erro HTTP $($resp.StatusCode) em $arquivo. Mantendo arquivo atual."
            return
        }
        $json = $resp.Content.ReadAsStringAsync().Result | ConvertFrom-Json
        return $json
    } catch {
        Write-Warning "Falha ao buscar $arquivo`: $_"
        return $null
    }
}

function OSM-ParaGeoJsonLinhas ($data) {
    $features = @()
    foreach ($el in $data.elements) {
        if ($el.type -eq "way" -and $el.geometry.Count -ge 2) {
            $coords = $el.geometry | ForEach-Object { @($_.lon, $_.lat) }
            $features += [PSCustomObject]@{
                type = "Feature"
                properties = [PSCustomObject]@{ nome = if ($el.tags.name) { $el.tags.name } else { "" } }
                geometry = [PSCustomObject]@{ type = "LineString"; coordinates = $coords }
            }
        }
    }
    return $features
}

function OSM-ParaGeoJsonPontos ($data) {
    $features = @()
    foreach ($el in $data.elements) {
        if ($el.type -eq "node") {
            $features += [PSCustomObject]@{
                type = "Feature"
                properties = [PSCustomObject]@{ nome = if ($el.tags.name) { $el.tags.name } else { "" } }
                geometry = [PSCustomObject]@{ type = "Point"; coordinates = @($el.lon, $el.lat) }
            }
        }
    }
    return $features
}

# Bbox: Recife + Olinda + Jaboatão
$bbox = "-8.25,-35.10,-7.90,-34.82"

# Ciclovias
$qCiclo = "[out:json][timeout:90];(way[`"highway`"=`"cycleway`"]($bbox);way[`"cycleway`"=`"track`"]($bbox););out geom;"
$dataCiclo = Buscar-OSM $qCiclo "ciclovias.geojson"
if ($dataCiclo) {
    $features = OSM-ParaGeoJsonLinhas $dataCiclo
    [PSCustomObject]@{ type = "FeatureCollection"; features = $features } |
        ConvertTo-Json -Depth 10 -Compress | Set-Content "$base\ciclovias.geojson" -Encoding UTF8
    Write-Host "ciclovias.geojson: $($features.Count) trechos"
}

# Pontos de ônibus
$qOnibus = "[out:json][timeout:90];node[`"highway`"=`"bus_stop`"]($bbox);out body;"
$dataOnibus = Buscar-OSM $qOnibus "onibus.geojson"
if ($dataOnibus) {
    $features = OSM-ParaGeoJsonPontos $dataOnibus
    [PSCustomObject]@{ type = "FeatureCollection"; features = $features } |
        ConvertTo-Json -Depth 10 -Compress | Set-Content "$base\onibus.geojson" -Encoding UTF8
    Write-Host "onibus.geojson: $($features.Count) pontos"
}

Write-Host "Pronto. Reinicie o backend para carregar os dados novos."
