import { CircleAlert, CircleCheck, TriangleAlert, X } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { escutarAlertas, type Alerta } from '../servicos/alertas'

export function Toasts() {
  const [itens, definirItens] = useState<Alerta[]>([])

  useEffect(() => {
    return escutarAlertas((alerta) => {
      definirItens((atuais) => [...atuais, alerta])
    })
  }, [])

  function fechar(id: number) {
    definirItens((atuais) => atuais.filter((item) => item.id !== id))
  }

  if (itens.length === 0) {
    return null
  }

  return (
    <div className="toasts" aria-live="polite">
      {itens.map((item) => (
        <Toast key={item.id} alerta={item} aoFechar={() => fechar(item.id)} />
      ))}
    </div>
  )
}

function Toast({ alerta, aoFechar }: { alerta: Alerta; aoFechar: () => void }) {
  const fecharRef = useRef(aoFechar)
  fecharRef.current = aoFechar

  useEffect(() => {
    const timer = window.setTimeout(() => fecharRef.current(), alerta.duracaoMs)
    return () => window.clearTimeout(timer)
  }, [alerta.duracaoMs])

  const Icone =
    alerta.tipo === 'sucesso' ? CircleCheck : alerta.tipo === 'erro' ? CircleAlert : TriangleAlert

  return (
    <div className={`toast toast-${alerta.tipo}`} role="status">
      <Icone size={18} aria-hidden="true" />
      <div className="toast-corpo">
        <strong>{alerta.titulo}</strong>
        {alerta.texto ? <p>{alerta.texto}</p> : null}
      </div>
      <button type="button" className="toast-fechar" aria-label="Fechar aviso" onClick={aoFechar}>
        <X size={14} />
      </button>
      <span
        className="toast-barra"
        style={{ animationDuration: `${alerta.duracaoMs}ms` }}
      />
    </div>
  )
}
