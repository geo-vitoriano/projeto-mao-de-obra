const moedaFmt = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const numeroFmt = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 })

export const moeda = (v) => (v === null || v === undefined ? '—' : moedaFmt.format(v))
export const numero = (v) => (v === null || v === undefined ? '—' : numeroFmt.format(v))

/** Datas sem horário (LocalDate) chegam como "2026-12-05"; com horário, em ISO UTC. */
export function data(valor) {
  if (!valor) return '—'
  if (/^\d{4}-\d{2}-\d{2}$/.test(valor)) {
    const [a, m, d] = valor.split('-')
    return `${d}/${m}/${a}`
  }
  return new Date(valor).toLocaleDateString('pt-BR')
}

export const dataHora = (valor) => (valor ? new Date(valor).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' }) : '—')

export const rotulos = {
  tipoServico: { CONSTRUCAO: 'Construção', REFORMA: 'Reforma' },
  tipoImovel: { CASA: 'Casa', APARTAMENTO: 'Apartamento', ESCRITORIO: 'Escritório' },
  situacaoCotacao: { ABERTA: 'Aberta', CONCLUIDA: 'Concluída', CANCELADA: 'Cancelada', EXPIRADA: 'Expirada' },
  situacaoProposta: { ATIVA: 'Ativa', SUBSTITUIDA: 'Substituída', RETIRADA: 'Retirada' },
  tipoPagamento: { A_VISTA: 'À vista', PARCELADO: 'Parcelado', ENTRADA_MAIS_PARCELAS: 'Entrada + parcelas' }
}

export function pagamento(p) {
  if (!p) return '—'
  if (p.tipo === 'A_VISTA') return 'À vista'
  const juros = p.comJuros ? ' com juros' : ' sem juros'
  if (p.tipo === 'PARCELADO') return `${p.numeroParcelas}x${juros}`
  return `${p.percentualEntrada}% + ${p.numeroParcelas}x${juros}`
}

export const UFS = ['AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA',
  'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO']

/** Data local (aaaa-mm-dd) daqui a N dias, para valores padrão de formulário. */
export function diasAFrente(dias) {
  const d = new Date()
  d.setDate(d.getDate() + dias)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
