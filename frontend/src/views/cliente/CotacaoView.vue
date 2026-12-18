<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  ArrowLeft,
  Award,
  CheckCircle2,
  Clock,
  CreditCard,
  Mail,
  Phone,
  Sliders,
  TrendingDown,
  Tag,
  AlertCircle,
  Ban,
  BarChart3,
  MapPin,
  Ruler,
  Calendar,
  Copy
} from 'lucide-vue-next'
import { api, query } from '../../api'
import { moeda, numero, data, dataHora, rotulos, pagamento } from '../../formatos'
import { configPrecos, configDispersao, configNotas } from '../../graficos'
import { mostrarToast } from '../../toast'
import Grafico from '../../components/Grafico.vue'
import StatusBadge from '../../components/StatusBadge.vue'
import KpiCard from '../../components/KpiCard.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'
import ModalConfirmacao from '../../components/ModalConfirmacao.vue'

const props = defineProps({ id: { type: String, required: true } })

const cotacao = ref(null)
const propostas = ref([])
const dashboard = ref(null)
const escolhida = ref(null)
const ordenarPor = ref('RANKING')
const pesos = ref(null)
const erro = ref('')
const carregando = ref(true)
const ocupado = ref(false)

const propostaParaEscolher = ref(null)
const modalCancelarAberto = ref(false)

const aberta = computed(() => cotacao.value?.situacao === 'ABERTA')
const somaPesos = computed(() => (pesos.value ? Object.values(pesos.value).reduce((s, v) => s + Number(v || 0), 0) : 0))

const propostasOrdenadas = computed(() => [...propostas.value].sort((a, b) => (a.posicao ?? 999) - (b.posicao ?? 999)))
const melhorIndicacao = computed(() => {
  if (!propostas.value.length) return null
  return propostas.value.find((p) => p.recomendada) || propostas.value[0]
})

const itensDashboard = computed(() => (dashboard.value?.disponivel ? dashboard.value.propostas : []))
const graficoPrecos = computed(() => configPrecos(itensDashboard.value))
const graficoDispersao = computed(() => configDispersao(itensDashboard.value))
const graficoNotas = computed(() => configNotas(itensDashboard.value))

const criteriosPesos = [
  { chave: 'preco', rotulo: 'Preço', cor: 'text-teal-700' },
  { chave: 'prazo', rotulo: 'Prazo', cor: 'text-amber-700' },
  { chave: 'pagamento', rotulo: 'Pagamento', cor: 'text-emerald-700' },
  { chave: 'marca', rotulo: 'Marca', cor: 'text-slate-700' }
]

const presetsPesos = [
  { rotulo: 'Menor preço', pesos: { preco: 70, prazo: 15, pagamento: 10, marca: 5 } },
  { rotulo: 'Equilibrado', pesos: { preco: 45, prazo: 25, pagamento: 20, marca: 10 } },
  { rotulo: 'Entrega mais rápida', pesos: { preco: 20, prazo: 60, pagamento: 10, marca: 10 } }
]

function aplicarPreset(preset) {
  pesos.value = { ...preset.pesos }
}

function presetAtivo(preset) {
  if (!pesos.value) return false
  return Object.entries(preset.pesos).every(([k, v]) => Number(pesos.value[k]) === v)
}

async function copiarTexto(valor, rotulo) {
  try {
    await navigator.clipboard.writeText(valor)
    mostrarToast(`${rotulo} copiado para a área de transferência!`, 'sucesso', 2500)
  } catch {
    mostrarToast('Não foi possível copiar automaticamente.', 'erro')
  }
}

const pct = (nota0a1) => `${Math.round(Number(nota0a1 || 0) * 100)}%`

async function carregarPropostas() {
  propostas.value = await api.get(`/cotacoes/${props.id}/propostas` + query({ ordenarPor: ordenarPor.value }))
}

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    cotacao.value = await api.get(`/cotacoes/${props.id}`)
    pesos.value = { ...cotacao.value.pesos }
    await carregarPropostas()
    dashboard.value = await api.get(`/cotacoes/${props.id}/dashboard`)
    escolhida.value = cotacao.value.propostaEscolhidaId
      ? await api.get(`/cotacoes/${props.id}/propostas/${cotacao.value.propostaEscolhidaId}`)
      : null
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}

async function executar(acao, sucesso) {
  erro.value = ''
  ocupado.value = true
  try {
    await acao()
    mostrarToast(sucesso, 'sucesso')
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
  } finally {
    ocupado.value = false
  }
}

async function confirmarEscolha() {
  if (!propostaParaEscolher.value) return
  const p = propostaParaEscolher.value
  await executar(
    () => api.post(`/cotacoes/${props.id}/escolha`, { propostaId: p.propostaId }),
    `Proposta de ${p.empresa.nomeFantasia} escolhida! E-mail e notificação por WhatsApp enviados para a empresa vencedora e para o proprietário da obra.`
  )
  propostaParaEscolher.value = null
}

function salvarPesos() {
  const corpo = Object.fromEntries(Object.entries(pesos.value).map(([k, v]) => [k, Number(v)]))
  executar(() => api.patch(`/cotacoes/${props.id}/pesos`, corpo), 'Pesos atualizados e ranking recalculado.')
}

async function confirmarCancelamento() {
  await executar(() => api.post(`/cotacoes/${props.id}/cancelamento`), 'Cotação cancelada.')
  modalCancelarAberto.value = false
}

onMounted(carregar)
</script>

<template>
  <div class="space-y-6">
    <!-- Carregando -->
    <div v-if="carregando && !cotacao" class="space-y-4">
      <SkeletonCard :linhas="2" />
      <SkeletonCard :linhas="4" />
    </div>

    <!-- Erro fatal -->
    <div v-else-if="erro && !cotacao" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <template v-if="cotacao">
      <!-- Cabeçalho -->
      <div class="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <RouterLink to="/cotacoes" class="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-800">
            <ArrowLeft class="h-3.5 w-3.5" />
            Voltar para minhas cotações
          </RouterLink>
          <div class="mt-2 flex flex-wrap items-center gap-2.5">
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">Cotação #{{ cotacao.id }}</h1>
            <StatusBadge :tipo="cotacao.situacao" :texto="rotulos.situacaoCotacao[cotacao.situacao]" />
          </div>
          <div class="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-slate-500">
            <span class="font-medium text-slate-700">
              {{ rotulos.tipoServico[cotacao.tipoServico] }} · {{ rotulos.tipoImovel[cotacao.tipoImovel] }}
            </span>
            <span class="inline-flex items-center gap-1"><Ruler class="h-3.5 w-3.5" /> {{ numero(cotacao.areaM2) }} m²</span>
            <span class="inline-flex items-center gap-1"><MapPin class="h-3.5 w-3.5" /> {{ cotacao.regiao.cidade }}/{{ cotacao.regiao.uf }}</span>
            <span class="inline-flex items-center gap-1">
              <Calendar class="h-3.5 w-3.5" />
              Propostas até {{ dataHora(cotacao.prazoPropostasAte) }}
              <span v-if="cotacao.prazoPropostasEncerrado" class="font-semibold text-amber-700">(encerrado)</span>
            </span>
          </div>
        </div>

        <button
          v-if="aberta"
          type="button"
          class="inline-flex items-center justify-center gap-1.5 self-start rounded-xl border border-rose-200 bg-white px-3.5 py-2 text-xs font-semibold text-rose-700 transition hover:bg-rose-50 disabled:opacity-50"
          :disabled="ocupado"
          @click="modalCancelarAberto = true"
        >
          <Ban class="h-3.5 w-3.5" />
          Cancelar cotação
        </button>
      </div>

      <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
        <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
        <span>{{ erro }}</span>
      </div>

      <!-- Barra de navegação rápida interna -->
      <nav v-if="propostas.length" class="flex flex-wrap items-center gap-2">
        <a
          v-if="melhorIndicacao && !escolhida"
          href="#secao-indicacao"
          class="rounded-full border border-slate-200 bg-white px-3.5 py-1.5 text-xs font-semibold text-slate-700 shadow-2xs transition hover:border-emerald-400 hover:bg-emerald-50 hover:text-emerald-800"
        >
          Indicação #1
        </a>
        <a
          href="#secao-propostas"
          class="rounded-full border border-slate-200 bg-white px-3.5 py-1.5 text-xs font-semibold text-slate-700 shadow-2xs transition hover:border-amber-400 hover:bg-amber-50"
        >
          Propostas ({{ propostas.length }})
        </a>
        <a
          v-if="aberta && pesos"
          href="#secao-pesos"
          class="rounded-full border border-slate-200 bg-white px-3.5 py-1.5 text-xs font-semibold text-slate-700 shadow-2xs transition hover:border-amber-400 hover:bg-amber-50"
        >
          Ajustar pesos
        </a>
        <a
          v-if="dashboard?.disponivel"
          href="#secao-graficos"
          class="rounded-full border border-slate-200 bg-white px-3.5 py-1.5 text-xs font-semibold text-slate-700 shadow-2xs transition hover:border-teal-400 hover:bg-teal-50 hover:text-teal-800"
        >
          Gráficos
        </a>
      </nav>

      <!-- Card Empresa Escolhida (quando concluída) -->
      <section
        v-if="escolhida"
        class="rounded-2xl border-2 border-emerald-500/40 bg-emerald-50/70 p-6 shadow-xs"
      >
        <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <div class="inline-flex items-center gap-1.5 rounded-full bg-emerald-600 px-3 py-1 text-xs font-semibold text-white">
              <CheckCircle2 class="h-3.5 w-3.5" />
              Empresa escolhida ({{ cotacao.posicaoRankingEscolhida }}º no ranking)
            </div>
            <h2 class="mt-3 text-xl font-bold text-slate-900">{{ escolhida.empresa.nomeFantasia }}</h2>
            <p class="mt-1 text-sm text-slate-700">
              Valor total de <strong>{{ moeda(escolhida.precoTotal) }}</strong> · Prazo de
              <strong>{{ escolhida.prazoConclusaoDias }} dias</strong> · {{ pagamento(escolhida.pagamento) }}
            </p>
            <p class="mt-2 inline-flex items-center gap-1.5 rounded-lg bg-emerald-100/80 px-2.5 py-1 text-xs font-medium text-emerald-900">
              <Mail class="h-3.5 w-3.5 shrink-0 text-emerald-700" />
              E-mail e notificação por WhatsApp enviados para {{ escolhida.empresa.nomeFantasia }} e para o proprietário da obra.
            </p>
          </div>
          <div v-if="escolhida.contato" class="flex flex-col gap-2 rounded-xl border border-emerald-200 bg-white p-4 text-sm shadow-xs">
            <span class="text-xs font-semibold tracking-wide text-emerald-700 uppercase">Contatos liberados</span>
            <div class="flex items-center justify-between gap-3">
              <a :href="`mailto:${escolhida.contato.email}`" class="inline-flex items-center gap-2 font-medium text-slate-800 hover:text-teal-700">
                <Mail class="h-4 w-4 shrink-0 text-teal-600" />
                <span>{{ escolhida.contato.email }}</span>
              </a>
              <button
                type="button"
                class="rounded-lg p-1.5 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                title="Copiar e-mail"
                @click="copiarTexto(escolhida.contato.email, 'E-mail')"
              >
                <Copy class="h-3.5 w-3.5" />
              </button>
            </div>
            <div class="flex items-center justify-between gap-3">
              <span class="inline-flex items-center gap-2 font-medium text-slate-800">
                <Phone class="h-4 w-4 shrink-0 text-teal-600" />
                <span>{{ escolhida.contato.telefone }}</span>
              </span>
              <button
                type="button"
                class="rounded-lg p-1.5 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                title="Copiar telefone"
                @click="copiarTexto(escolhida.contato.telefone, 'Telefone')"
              >
                <Copy class="h-3.5 w-3.5" />
              </button>
            </div>
          </div>
        </div>
      </section>

      <!-- Hero Card: #1 Melhor Indicação (destaque da banca) -->
      <section
        id="secao-indicacao"
        v-if="melhorIndicacao && !escolhida"
        class="relative scroll-mt-6 overflow-hidden rounded-2xl border-2 border-emerald-500/40 bg-white p-6 shadow-sm"
      >
        <div class="pointer-events-none absolute -top-16 -right-16 h-48 w-48 rounded-full bg-emerald-500/10 blur-2xl" />
        <div class="relative z-10 flex flex-col gap-6 lg:flex-row lg:items-center lg:justify-between">
          <div class="space-y-3">
            <div class="flex flex-wrap items-center gap-2">
              <span class="inline-flex items-center gap-1.5 rounded-full bg-emerald-600 px-3 py-1 text-xs font-bold text-white shadow-xs">
                <Award class="h-3.5 w-3.5" />
                #{{ melhorIndicacao.posicao }} Melhor indicação
              </span>
              <span class="rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-semibold text-amber-800 ring-1 ring-amber-600/20">
                Nota {{ numero(melhorIndicacao.notaFinal) }} / 100
              </span>
            </div>

            <div>
              <h2 class="text-2xl font-bold tracking-tight text-slate-900">{{ melhorIndicacao.empresa.nomeFantasia }}</h2>
              <p class="mt-1 text-sm text-slate-500">
                Material: <strong class="text-slate-700">{{ moeda(melhorIndicacao.precoMaterial) }}</strong> ·
                Mão de obra: <strong class="text-slate-700">{{ moeda(melhorIndicacao.precoMaoDeObra) }}</strong>
              </p>
            </div>

            <div class="flex flex-wrap gap-3 pt-1 text-xs text-slate-600">
              <span class="inline-flex items-center gap-1.5 rounded-lg bg-slate-100 px-2.5 py-1.5 font-medium">
                <Clock class="h-3.5 w-3.5 text-amber-600" />
                {{ melhorIndicacao.prazoConclusaoDias }} dias
              </span>
              <span class="inline-flex items-center gap-1.5 rounded-lg bg-slate-100 px-2.5 py-1.5 font-medium">
                <CreditCard class="h-3.5 w-3.5 text-teal-600" />
                {{ pagamento(melhorIndicacao.pagamento) }}
              </span>
              <span class="inline-flex items-center gap-1.5 rounded-lg bg-slate-100 px-2.5 py-1.5 font-medium">
                <Tag class="h-3.5 w-3.5 text-slate-500" />
                {{ melhorIndicacao.marcas.join(', ') }}
              </span>
            </div>

            <!-- Breakdown das notas por critério -->
            <div v-if="melhorIndicacao.notas" class="grid max-w-xl grid-cols-2 gap-3 pt-2 sm:grid-cols-4">
              <div
                v-for="(rotulo, chave) in { preco: 'Preço', prazo: 'Prazo', pagamento: 'Pagamento', marca: 'Marca' }"
                :key="chave"
                class="rounded-xl border border-slate-100 bg-slate-50 p-2.5"
              >
                <div class="flex items-center justify-between text-[11px] font-medium text-slate-500">
                  <span>{{ rotulo }}</span>
                  <span class="font-bold text-slate-800">{{ pct(melhorIndicacao.notas[chave]) }}</span>
                </div>
                <div class="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-200">
                  <div
                    class="h-full rounded-full bg-emerald-500"
                    :style="{ width: pct(melhorIndicacao.notas[chave]) }"
                  />
                </div>
              </div>
            </div>
          </div>

          <div class="flex flex-col items-start gap-3 border-t border-slate-100 pt-4 lg:items-end lg:border-t-0 lg:pt-0">
            <div class="lg:text-right">
              <p class="text-xs font-medium tracking-wide text-slate-500 uppercase">Valor total</p>
              <p class="text-3xl font-extrabold tracking-tight text-slate-900">{{ moeda(melhorIndicacao.precoTotal) }}</p>
              <p class="text-xs text-slate-400">Válida até {{ data(melhorIndicacao.validadeAte) }}</p>
            </div>
            <button
              v-if="aberta"
              type="button"
              :disabled="ocupado"
              class="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 disabled:opacity-50 lg:w-auto"
              @click="propostaParaEscolher = melhorIndicacao"
            >
              <CheckCircle2 class="h-4 w-4" />
              Escolher esta empresa
            </button>
          </div>
        </div>
      </section>

      <!-- Descrição da obra -->
      <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
        <h2 class="text-xs font-semibold tracking-wide text-slate-500 uppercase">Descrição do serviço</h2>
        <p class="mt-2 text-sm leading-relaxed whitespace-pre-line text-slate-700">{{ cotacao.descricao }}</p>
      </section>

      <!-- KPIs do comparativo -->
      <template v-if="dashboard?.disponivel">
        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <KpiCard rotulo="Menor preço" :valor="moeda(dashboard.indicadores.menorPreco)" destaque="teal">
            <template #icone><TrendingDown class="h-5 w-5" /></template>
          </KpiCard>
          <KpiCard
            rotulo="Economia potencial"
            :valor="moeda(dashboard.indicadores.economiaPotencial)"
            :subtitulo="`${numero(dashboard.indicadores.economiaPercentual)}% abaixo da média`"
            destaque="emerald"
          >
            <template #icone><Award class="h-5 w-5" /></template>
          </KpiCard>
          <KpiCard
            rotulo="Preço médio"
            :valor="moeda(dashboard.indicadores.precoMedio)"
            :subtitulo="`Maior: ${moeda(dashboard.indicadores.maiorPreco)}`"
            destaque="slate"
          >
            <template #icone><BarChart3 class="h-5 w-5" /></template>
          </KpiCard>
          <KpiCard
            rotulo="Faixa de prazos"
            :valor="`${dashboard.indicadores.menorPrazoDias}–${dashboard.indicadores.maiorPrazoDias} dias`"
            destaque="amber"
          >
            <template #icone><Clock class="h-5 w-5" /></template>
          </KpiCard>
        </div>
      </template>

      <div
        v-else-if="dashboard && !dashboard.disponivel"
        class="rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3.5 text-sm text-amber-900"
      >
        {{ dashboard.mensagem }}. Propostas recebidas até agora: <strong>{{ dashboard.quantidadePropostas }}</strong>.
      </div>

      <!-- Tabela comparativa de todas as propostas -->
      <section id="secao-propostas" class="scroll-mt-6 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
        <div class="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <h2 class="text-base font-bold text-slate-900">Todas as propostas ({{ propostas.length }})</h2>
          <div class="flex items-center gap-2">
            <span class="text-xs font-medium text-slate-500">Ordenar por</span>
            <select
              v-model="ordenarPor"
              class="rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-800 outline-none focus:border-amber-500"
              @change="carregarPropostas"
            >
              <option value="RANKING">Ranking da indicação</option>
              <option value="PRECO">Menor preço</option>
              <option value="PRAZO">Menor prazo</option>
            </select>
          </div>
        </div>

        <EmptyState
          v-if="!propostas.length"
          titulo="Aguardando propostas"
          descricao="Assim que as empresas da região enviarem seus orçamentos, o ranking e os gráficos aparecerão aqui."
        >
          <template #icone><Clock class="h-6 w-6" /></template>
        </EmptyState>

        <div v-else class="overflow-x-auto">
          <table class="w-full min-w-[780px] border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-slate-200 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                <th class="py-3 pr-3">Posição</th>
                <th class="px-3 py-3">Empresa</th>
                <th class="px-3 py-3 text-right">Nota</th>
                <th class="px-3 py-3 text-right">Preço total</th>
                <th class="px-3 py-3 text-right">Material / Obra</th>
                <th class="px-3 py-3 text-right">Prazo</th>
                <th class="px-3 py-3">Pagamento</th>
                <th class="px-3 py-3">Marcas</th>
                <th class="py-3 pl-3 text-right">Ação</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr
                v-for="p in propostasOrdenadas"
                :key="p.propostaId"
                class="transition hover:bg-slate-50/80"
                :class="{
                  'bg-emerald-50/50': p.propostaId === cotacao.propostaEscolhidaId || (p.recomendada && !escolhida)
                }"
              >
                <td class="py-3.5 pr-3 whitespace-nowrap">
                  <div class="flex items-center gap-1.5">
                    <span class="font-bold text-slate-900">{{ p.posicao }}º</span>
                    <StatusBadge v-if="p.posicao === 1" tipo="RECOMENDADA" texto="Indicada" />
                    <StatusBadge v-else-if="p.recomendada" tipo="RECOMENDADA" texto="Recomendada" />
                  </div>
                </td>
                <td class="px-3 py-3.5 font-semibold text-slate-900">{{ p.empresa.nomeFantasia }}</td>
                <td class="px-3 py-3.5 text-right font-bold text-teal-700">{{ numero(p.notaFinal) }}</td>
                <td class="px-3 py-3.5 text-right font-bold text-slate-900">{{ moeda(p.precoTotal) }}</td>
                <td class="px-3 py-3.5 text-right text-xs text-slate-500">
                  {{ moeda(p.precoMaterial) }}<br />{{ moeda(p.precoMaoDeObra) }}
                </td>
                <td class="px-3 py-3.5 text-right whitespace-nowrap text-slate-700">{{ p.prazoConclusaoDias }} dias</td>
                <td class="px-3 py-3.5 text-slate-600">{{ pagamento(p.pagamento) }}</td>
                <td class="px-3 py-3.5 text-xs text-slate-600">{{ p.marcas.join(', ') }}</td>
                <td class="py-3.5 pl-3 text-right whitespace-nowrap">
                  <button
                    v-if="aberta"
                    type="button"
                    :disabled="ocupado"
                    class="rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-amber-500 hover:text-slate-950 disabled:opacity-50"
                    @click="propostaParaEscolher = p"
                  >
                    Escolher
                  </button>
                  <StatusBadge v-else-if="p.propostaId === cotacao.propostaEscolhidaId" tipo="CONCLUIDA" texto="Escolhida" />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <!-- Ajuste de pesos interativo -->
      <section id="secao-pesos" v-if="aberta && pesos" class="scroll-mt-6 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div class="mb-4 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 class="flex items-center gap-2 text-base font-bold text-slate-900">
              <Sliders class="h-4 w-4 text-amber-600" />
              Ajustar pesos da regra de indicação
            </h2>
            <p class="text-xs text-slate-500">Altere as prioridades e recalcule o ranking instantaneamente (soma obrigatória: 100%).</p>
          </div>
          <span
            class="inline-flex items-center gap-1.5 self-start rounded-full px-3 py-1 text-xs font-bold ring-1 ring-inset sm:self-auto"
            :class="somaPesos === 100 ? 'bg-emerald-50 text-emerald-700 ring-emerald-600/20' : 'bg-rose-50 text-rose-700 ring-rose-600/20'"
          >
            Soma: {{ somaPesos }}%
          </span>
        </div>

        <div class="mb-4 flex flex-wrap items-center gap-2">
          <span class="text-xs font-medium text-slate-500">Perfis prontos:</span>
          <button
            v-for="preset in presetsPesos"
            :key="preset.rotulo"
            type="button"
            class="rounded-full px-3 py-1 text-xs font-semibold transition"
            :class="
              presetAtivo(preset)
                ? 'bg-slate-900 text-amber-400'
                : 'border border-slate-200 bg-white text-slate-700 hover:border-amber-400 hover:bg-amber-50'
            "
            @click="aplicarPreset(preset)"
          >
            {{ preset.rotulo }}
          </button>
        </div>

        <form class="space-y-4" @submit.prevent="salvarPesos">
          <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div v-for="c in criteriosPesos" :key="c.chave" class="rounded-xl border border-slate-100 bg-slate-50 p-3.5">
              <div class="mb-2 flex items-center justify-between text-sm">
                <span class="font-medium text-slate-700">{{ c.rotulo }}</span>
                <span class="font-bold" :class="c.cor">{{ pesos[c.chave] }}%</span>
              </div>
              <input v-model.number="pesos[c.chave]" type="range" min="0" max="100" step="5" class="slider-amber w-full" />
            </div>
          </div>

          <div class="flex justify-end">
            <button
              type="submit"
              :disabled="ocupado || somaPesos !== 100"
              class="inline-flex items-center gap-2 rounded-xl bg-amber-500 px-5 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-50"
            >
              <Sliders class="h-4 w-4" />
              {{ ocupado ? 'Recalculando…' : 'Recalcular ranking' }}
            </button>
          </div>
        </form>
      </section>

      <!-- Gráficos comparativos -->
      <section id="secao-graficos" v-if="dashboard?.disponivel" class="scroll-mt-6 space-y-4">
        <h2 class="text-base font-bold text-slate-900">Análise visual das propostas</h2>
        <div class="grid grid-cols-1 gap-5 lg:grid-cols-2">
          <div class="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
            <h3 class="mb-3 text-sm font-semibold text-slate-800">Composição de preço (material × mão de obra)</h3>
            <Grafico :configuracao="graficoPrecos" descricao="Preço total de cada proposta, dividido em material e mão de obra" />
          </div>
          <div class="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
            <h3 class="mb-3 text-sm font-semibold text-slate-800">Relação preço × prazo</h3>
            <Grafico :configuracao="graficoDispersao" descricao="Preço total e prazo de cada proposta" />
          </div>
          <div class="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs lg:col-span-2">
            <h3 class="mb-3 text-sm font-semibold text-slate-800">Pontuação final no ranking (0 a 100)</h3>
            <Grafico :configuracao="graficoNotas" descricao="Nota final de cada proposta" />
          </div>
        </div>
      </section>
    </template>

    <!-- Modal de confirmação de escolha -->
    <ModalConfirmacao
      :aberto="Boolean(propostaParaEscolher)"
      titulo="Confirmar escolha da empresa"
      :descricao="
        propostaParaEscolher
          ? `Deseja escolher a proposta de ${propostaParaEscolher.empresa.nomeFantasia} no valor de ${moeda(propostaParaEscolher.precoTotal)} (${propostaParaEscolher.prazoConclusaoDias} dias)? A cotação será concluída e os contatos serão liberados.`
          : ''
      "
      texto-confirmar="Confirmar escolha"
      :ocupado="ocupado"
      @confirmar="confirmarEscolha"
      @cancelar="propostaParaEscolher = null"
    />

    <!-- Modal de confirmação de cancelamento -->
    <ModalConfirmacao
      :aberto="modalCancelarAberto"
      titulo="Cancelar esta cotação?"
      descricao="Esta ação encerrará a cotação e as empresas que enviaram proposta serão notificadas."
      texto-confirmar="Sim, cancelar cotação"
      variante="perigo"
      :ocupado="ocupado"
      @confirmar="confirmarCancelamento"
      @cancelar="modalCancelarAberto = false"
    />
  </div>
</template>
