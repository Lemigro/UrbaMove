import { useEffect, useState } from 'react'
import { Bike, Bus, Cloud, Pencil, Trash2 } from 'lucide-react'
import { Link } from 'react-router-dom'
import { alertaErro, alertaSucesso } from '../servicos/alertas'
import { atualizarMetaSemanal, editarViagem, obterImpacto, removerViagem } from '../servicos/api'
import type { RespostaImpacto, ViagemSalva } from '../tipos'
import { formatarKg } from '../utilitarios/formatacao'

const ROTULO_MODAL = {
  pe: 'A pé',
  bicicleta: 'Bicicleta',
  coletivo: 'Coletivo',
  carro: 'Carro',
} as const

export function PaginaImpacto() {
  const [impacto, definirImpacto] = useState<RespostaImpacto | null>(null)
  const [erro, definirErro] = useState('')
  const [editandoId, definirEditandoId] = useState<string | null>(null)
  const [origemEdit, definirOrigemEdit] = useState('')
  const [destinoEdit, definirDestinoEdit] = useState('')

  useEffect(() => {
    obterImpacto()
      .then(definirImpacto)
      .catch((falha: Error) => {
        definirErro(falha.message)
        void alertaErro('Não foi possível carregar o painel', falha.message)
      })
  }, [])

  async function salvarEdicao(id: string) {
    try {
      const resposta = await editarViagem(id, origemEdit, destinoEdit)
      definirImpacto(resposta)
      definirEditandoId(null)
      void alertaSucesso('Viagem atualizada')
    } catch (falha) {
      void alertaErro(
        'Não foi possível atualizar',
        falha instanceof Error ? falha.message : 'Tente novamente.',
      )
    }
  }

  async function excluir(id: string) {
    try {
      const resposta = await removerViagem(id)
      definirImpacto(resposta)
      if (editandoId === id) definirEditandoId(null)
      void alertaSucesso('Viagem excluída')
    } catch (falha) {
      void alertaErro(
        'Não foi possível excluir',
        falha instanceof Error ? falha.message : 'Tente novamente.',
      )
    }
  }

  function iniciarEdicao(viagem: ViagemSalva) {
    definirEditandoId(viagem.id)
    definirOrigemEdit(viagem.origemNome ?? '')
    definirDestinoEdit(viagem.destinoNome ?? '')
  }

  if (erro) {
    return (
      <div className="page">
        <p className="lede">Não foi possível carregar o painel da semana.</p>
      </div>
    )
  }

  if (!impacto) {
    return (
      <div className="page">
        <p className="lede">Carregando o painel da semana…</p>
      </div>
    )
  }

  const { perfil, estatisticas } = impacto
  const progresso = Math.min(100, (estatisticas.kgEvitado / perfil.metaSemanalKg) * 100)
  const viagens = perfil.viagens

  return (
    <div className="page">
      <p className="kicker">Painel de impacto</p>
      <h1>A semana em números</h1>
      <p className="lede">
        {perfil.nome ? `Olá, ${perfil.nome}. ` : ''}
        Acompanhe o CO₂ evitado e o progresso das metas 11.2, 11.6 e 13.3 nesta semana.
      </p>

      <div className="stats">
        <article className="card">
          <p className="stat-label">
            <Cloud size={16} aria-hidden="true" /> CO₂ evitado vs. carro
          </p>
          <p className="stat-value">{formatarKg(estatisticas.kgEvitado)}</p>
          <p className="stat-meta">ODS 11.6 · 13.3</p>
        </article>
        <article className="card">
          <p className="stat-label">
            <Bike size={16} aria-hidden="true" /> Km ativos (pé e bike)
          </p>
          <p className="stat-value">{estatisticas.kmAtivos.toFixed(1).replace('.', ',')}</p>
          <p className="stat-meta">ODS 11.2 · 3</p>
        </article>
        <article className="card">
          <p className="stat-label">
            <Bus size={16} aria-hidden="true" /> Viagens no coletivo
          </p>
          <p className="stat-value">{estatisticas.viagensColetivo}</p>
          <p className="stat-meta">ODS 11.2</p>
        </article>
      </div>

      <section className="card goal">
        <label>
          Meta semanal de CO₂ evitado (kg)
          <input
            type="number"
            min={0.5}
            step={0.5}
            value={perfil.metaSemanalKg}
            onChange={(evento) => {
              const kg = Number(evento.target.value)
              if (!Number.isFinite(kg) || kg <= 0) return
              void atualizarMetaSemanal(kg)
                .then(definirImpacto)
                .catch((falha: Error) => {
                  void alertaErro('Não foi possível atualizar a meta', falha.message)
                })
            }}
          />
        </label>
        <div className="bar" aria-label="Progresso da meta semanal">
          <span style={{ width: `${progresso}%` }} />
        </div>
        <p>
          {formatarKg(estatisticas.kgEvitado)} de {formatarKg(perfil.metaSemanalKg)} nesta semana
          {estatisticas.viagens.length === 0 ? ' — salve uma viagem em Planejar para começar.' : '.'}
        </p>
      </section>

      <section>
        <h2>Viagens</h2>
        {viagens.length === 0 ? (
          <p>
            Nenhuma viagem registrada.{' '}
            <Link to="/planejar">Planeje um trajeto</Link> para começar.
          </p>
        ) : (
          <ul className="lista-viagens">
            {viagens.map((viagem) => {
              const emEdicao = editandoId === viagem.id
              return (
                <li key={viagem.id} className="card viagem-item">
                  <p className="viagem-quando">{new Date(viagem.em).toLocaleString('pt-BR')}</p>
                  <div className="viagem-campos">
                    <label>
                      Origem
                      {emEdicao ? (
                        <input
                          type="text"
                          value={origemEdit}
                          onChange={(evento) => definirOrigemEdit(evento.target.value)}
                        />
                      ) : (
                        <span>{viagem.origemNome ?? viagem.origemId ?? 'Origem'}</span>
                      )}
                    </label>
                    <label>
                      Destino
                      {emEdicao ? (
                        <input
                          type="text"
                          value={destinoEdit}
                          onChange={(evento) => definirDestinoEdit(evento.target.value)}
                        />
                      ) : (
                        <span>{viagem.destinoNome ?? viagem.destinoId ?? 'Destino'}</span>
                      )}
                    </label>
                    <p className="viagem-meta">
                      <strong>{ROTULO_MODAL[viagem.modal]}</strong>
                      <span>{formatarKg(viagem.co2g / 1000)}</span>
                    </p>
                  </div>
                  <div className="table-acoes">
                    {emEdicao ? (
                      <>
                        <button type="button" className="btn pequeno" onClick={() => void salvarEdicao(viagem.id)}>
                          Salvar
                        </button>
                        <button
                          type="button"
                          className="btn quiet pequeno"
                          onClick={() => definirEditandoId(null)}
                        >
                          Cancelar
                        </button>
                      </>
                    ) : (
                      <>
                        <button
                          type="button"
                          className="btn pequeno btn-editar"
                          onClick={() => iniciarEdicao(viagem)}
                        >
                          <Pencil size={14} aria-hidden="true" />
                          Editar
                        </button>
                        <button
                          type="button"
                          className="btn pequeno btn-excluir"
                          onClick={() => void excluir(viagem.id)}
                        >
                          <Trash2 size={14} aria-hidden="true" />
                          Excluir
                        </button>
                      </>
                    )}
                  </div>
                </li>
              )
            })}
          </ul>
        )}
      </section>
    </div>
  )
}
