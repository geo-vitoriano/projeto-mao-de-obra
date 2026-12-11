const moedaFmt = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const moedaSemSimboloFmt = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const numeroFmt = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 1 })

export const moeda = (v) => (v === null || v === undefined ? '—' : moedaFmt.format(v))
export const numero = (v) => (v === null || v === undefined ? '—' : numeroFmt.format(v))

/**
 * Formata um número (ex.: 1500.5) para exibição em campo monetário pt-BR ("1.500,50").
 * Retorna string vazia quando nulo/indefinido para respeitar o atributo `required`.
 */
export function formatarValorMoeda(valor) {
  if (valor === null || valor === undefined || valor === '' || Number.isNaN(Number(valor))) return ''
  return moedaSemSimboloFmt.format(Number(valor))
}

/**
 * Máscara monetária em tempo real (estilo centavos): ao digitar apenas números,
 * aplica ponto de milhar e vírgula decimal imediatamente (ex.: "150050" -> "1.500,50")
 * e devolve o valor numérico puro (1500.5) pronto para envio ao backend (BigDecimal).
 */
export function mascaraMoeda(texto, maxDigitos = 12) {
  const digitos = String(texto ?? '').replace(/\D/g, '').slice(0, maxDigitos)
  if (!digitos) return { texto: '', valor: null }
  const centavos = Number(digitos)
  const valor = Number((centavos / 100).toFixed(2))
  return { texto: moedaSemSimboloFmt.format(valor), valor }
}

/**
 * Interpreta texto colado em campo monetário ("R$ 1.500,50", "1500.50", "1500,5", "1500")
 * e retorna o texto formatado em pt-BR e o valor numérico correspondente.
 */
export function interpretarMoedaColada(texto, maxDigitos = 12) {
  const limpo = String(texto ?? '').trim().replace(/[^\d.,]/g, '')
  if (!limpo) return { texto: '', valor: null }

  const ultimaVirgula = limpo.lastIndexOf(',')
  const ultimoPonto = limpo.lastIndexOf('.')
  let normalizado

  if (ultimaVirgula !== -1 && ultimoPonto !== -1) {
    // O último separador indica o decimal (ex.: "1.500,50" ou "1,500.50")
    if (ultimaVirgula > ultimoPonto) {
      normalizado = limpo.replace(/\./g, '').replace(',', '.')
    } else {
      normalizado = limpo.replace(/,/g, '')
    }
  } else if (ultimaVirgula !== -1) {
    normalizado = limpo.replace(',', '.')
  } else if (ultimoPonto !== -1) {
    const depois = limpo.slice(ultimoPonto + 1)
    // "1.500" (3 dígitos após ponto) é milhar; "1500.50" ou "1500.5" é decimal
    normalizado = depois.length === 3 ? limpo.replace(/\./g, '') : limpo
  } else {
    normalizado = limpo
  }

  const numeroColado = Number(normalizado)
  if (!Number.isFinite(numeroColado) || numeroColado < 0) return { texto: '', valor: null }

  const maxValor = (10 ** (maxDigitos - 2)) - 0.01
  const limitado = Math.min(numeroColado, maxValor)
  const valor = Number(limitado.toFixed(2))
  return { texto: moedaSemSimboloFmt.format(valor), valor }
}

/**
 * Máscara decimal pt-BR (ex.: área em m²): adiciona ponto de milhar automaticamente
 * na parte inteira e aceita vírgula para casas decimais (ex.: "1500,5" -> "1.500,5").
 * Devolve `valor` numérico puro (1500.5) para envio ao backend.
 */
export function mascaraDecimal(texto, maxInteiros = 5, maxDecimais = 2) {
  const bruto = String(texto ?? '')
  if (!bruto.trim()) return { texto: '', valor: null }

  const temVirgula = bruto.includes(',')
  let parteInteira = ''
  let parteDecimal = ''

  if (temVirgula) {
    const idx = bruto.indexOf(',')
    parteInteira = bruto.slice(0, idx).replace(/\D/g, '')
    parteDecimal = bruto.slice(idx + 1).replace(/\D/g, '').slice(0, maxDecimais)
  } else {
    parteInteira = bruto.replace(/\D/g, '')
  }

  parteInteira = parteInteira.replace(/^0+(?=\d)/, '').slice(0, maxInteiros)
  if (!parteInteira && !temVirgula) return { texto: '', valor: null }

  const inteiroFormatado = (parteInteira || '0').replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  const textoFormatado = temVirgula ? `${inteiroFormatado},${parteDecimal}` : inteiroFormatado
  const valor = Number(`${parteInteira || '0'}.${parteDecimal || '0'}`)
  return { texto: textoFormatado, valor: Number.isFinite(valor) ? valor : null }
}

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
