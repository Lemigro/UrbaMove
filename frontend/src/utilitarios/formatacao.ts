export function formatarKg(kg: number): string {
  if (kg < 1) return `${Math.round(kg * 1000)} g`
  return `${kg.toFixed(1).replace('.', ',')} kg`
}

export function formatarBrl(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
}

export function formatarMinutos(min: number): string {
  if (min < 60) return `${min} min`
  const horas = Math.floor(min / 60)
  const resto = min % 60
  return resto ? `${horas} h ${resto} min` : `${horas} h`
}
