import { Chart } from 'chart.js/auto'
import { moeda, rotulos } from './formatos'

// Paleta alinhada ao Design System (spec 010): Teal, Âmbar, Esmeralda, Rose e Slate.
export const CORES = {
  teal: '#0d9488',
  amber: '#d97706',
  emerald: '#059669',
  rose: '#e11d48',
  slate: '#64748b',
  neutra: '#94a3b8',
  grade: '#e2e8f0',
  eixo: '#475569',
  superficie: '#ffffff'
}

Chart.defaults.color = CORES.eixo
Chart.defaults.borderColor = CORES.grade
Chart.defaults.font.family = "'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif"
Chart.defaults.maintainAspectRatio = false
Chart.defaults.plugins.legend.labels.boxWidth = 12
Chart.defaults.plugins.legend.labels.boxHeight = 12
Chart.defaults.plugins.legend.labels.usePointStyle = true
Chart.defaults.plugins.legend.labels.pointStyle = 'circle'
Chart.defaults.plugins.legend.position = 'top'
Chart.defaults.plugins.legend.align = 'start'

const moedaCompacta = (v) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', notation: 'compact', maximumFractionDigits: 1 }).format(v)

const barra = { borderRadius: 6, borderColor: CORES.superficie, borderWidth: 2, maxBarThickness: 38 }

const rotuloProposta = (i) => `${i.posicao}º ${i.empresa}`

/** RF-007-03: preço total de cada proposta, separado em material e mão de obra. */
export function configPrecos(itens) {
  return {
    type: 'bar',
    data: {
      labels: itens.map(rotuloProposta),
      datasets: [
        { label: 'Material', data: itens.map((i) => i.precoMaterial), backgroundColor: CORES.teal, ...barra },
        { label: 'Mão de obra', data: itens.map((i) => i.precoMaoDeObra), backgroundColor: CORES.amber, ...barra }
      ]
    },
    options: {
      scales: {
        x: { stacked: true, grid: { display: false } },
        y: { stacked: true, beginAtZero: true, ticks: { callback: moedaCompacta } }
      },
      plugins: {
        tooltip: {
          mode: 'index',
          callbacks: {
            label: (c) => `${c.dataset.label}: ${moeda(c.parsed.y)}`,
            footer: (cs) => `Total: ${moeda(cs.reduce((s, c) => s + c.parsed.y, 0))}`
          }
        }
      }
    }
  }
}

/** RF-007-04: preço × prazo, um ponto por proposta; recomendadas em destaque. */
export function configDispersao(itens) {
  const ponto = (i) => ({ x: i.prazoDias, y: i.precoTotal, empresa: i.empresa })
  const comum = { pointRadius: 8, pointHoverRadius: 10, borderColor: CORES.superficie, borderWidth: 2 }
  return {
    type: 'scatter',
    data: {
      datasets: [
        { label: 'Recomendadas', data: itens.filter((i) => i.recomendada).map(ponto), backgroundColor: CORES.emerald, ...comum },
        { label: 'Demais propostas', data: itens.filter((i) => !i.recomendada).map(ponto), backgroundColor: CORES.neutra, ...comum }
      ]
    },
    options: {
      scales: {
        x: { title: { display: true, text: 'Prazo de conclusão (dias)' }, beginAtZero: true },
        y: { title: { display: true, text: 'Preço total' }, beginAtZero: true, ticks: { callback: moedaCompacta } }
      },
      plugins: {
        tooltip: {
          callbacks: { label: (c) => `${c.raw.empresa}: ${moeda(c.raw.y)} em ${c.raw.x} dias` }
        }
      }
    }
  }
}

/** RF-007-05: nota final de cada proposta, em ordem de ranking. */
export function configNotas(itens) {
  return {
    type: 'bar',
    data: {
      labels: itens.map(rotuloProposta),
      datasets: [
        {
          label: 'Nota final',
          data: itens.map((i) => i.notaFinal),
          backgroundColor: itens.map((i) => (i.recomendada ? CORES.emerald : CORES.teal)),
          ...barra
        }
      ]
    },
    options: {
      indexAxis: 'y',
      scales: {
        x: { min: 0, max: 100, title: { display: true, text: 'Nota final (0 a 100)' } },
        y: { grid: { display: false } }
      },
      plugins: {
        legend: { display: false },
        tooltip: { callbacks: { label: (c) => `Nota: ${c.parsed.x.toLocaleString('pt-BR')}` } }
      }
    }
  }
}

/** RF-007-07: cotações por mês, empilhadas por situação. */
export function configCotacoesPorMes(meses) {
  const situacoes = ['ABERTA', 'CONCLUIDA', 'CANCELADA', 'EXPIRADA']
  const cores = [CORES.amber, CORES.emerald, CORES.rose, CORES.slate]
  const rotuloMes = (m) => {
    const [ano, mes] = m.split('-')
    return new Date(Number(ano), Number(mes) - 1, 1).toLocaleDateString('pt-BR', { month: 'short', year: 'numeric' })
  }
  return {
    type: 'bar',
    data: {
      labels: meses.map((m) => rotuloMes(m.mes)),
      datasets: situacoes.map((s, i) => ({
        label: rotulos.situacaoCotacao[s],
        data: meses.map((m) => m.porSituacao[s] ?? 0),
        backgroundColor: cores[i],
        ...barra
      }))
    },
    options: {
      scales: {
        x: { stacked: true, grid: { display: false } },
        y: { stacked: true, beginAtZero: true, ticks: { precision: 0 } }
      },
      plugins: { tooltip: { mode: 'index' } }
    }
  }
}
