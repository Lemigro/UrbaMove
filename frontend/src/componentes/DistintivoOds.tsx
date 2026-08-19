import type { SeloOds } from '../tipos'

const TOM: Record<string, string> = {
  '3': 'ods3',
  '7': 'ods7',
  '9': 'ods9',
  '10': 'ods10',
  '11': 'ods11',
  '13': 'ods13',
}

export function DistintivoOds({ selo }: { selo: SeloOds }) {
  return (
    <span className={`ods ${TOM[selo.codigo]}`}>
      ODS {selo.codigo} · {selo.meta}
    </span>
  )
}
