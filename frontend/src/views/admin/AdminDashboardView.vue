<script setup>
import { computed, onMounted, ref } from 'vue'
import { FileText, Layers, TrendingUp, Award, RefreshCw, AlertCircle } from 'lucide-vue-next'
import { api, query } from '../../api'
import { numero, dataHora, rotulos, diasAFrente } from '../../formatos'
import { configCotacoesPorMes } from '../../graficos'
import Grafico from '../../components/Grafico.vue'
import KpiCard from '../../components/KpiCard.vue'
import StatusBadge from '../../components/StatusBadge.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'

const filtro = ref({ de: diasAFrente(-90), ate: diasAFrente(0), regiaoId: '' })
const regioes = ref([])
const painel = ref(null)
const erro = ref('')
const carregando = ref(true)

const graficoMeses = computed(() => configCotacoesPorMes(painel.value?.cotacoesPorMes ?? []))

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    painel.value = await api.get('/admin/dashboard' + query(filtro.value))
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}

onMounted(async () => {
  try {
    regioes.value = await api.get('/regioes')
  } catch {
    /* o filtro por região é opcional */
  }
  await carregar()
})
</script>

<template>
  <div class="space-y-6">
    <div>
      <h1 class="text-2xl font-bold tracking-tight text-slate-900">Dashboard gerencial</h1>
      <p class="mt-1 text-sm text-slate-500">Indicadores agregados do sistema no período, preservando a privacidade dos clientes.</p>
    </div>

    <!-- Barra de filtros -->
    <form
      class="flex flex-wrap items-end gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
      @submit.prevent="carregar"
    >
      <div>
        <label class="mb-1 block text-xs font-semibold text-slate-500 uppercase">De</label>
        <input
          v-model="filtro.de"
          type="date"
          required
          class="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none focus:border-amber-500"
        />
      </div>
      <div>
        <label class="mb-1 block text-xs font-semibold text-slate-500 uppercase">Até</label>
        <input
          v-model="filtro.ate"
          type="date"
          required
          class="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none focus:border-amber-500"
        />
      </div>
      <div class="min-w-[180px] flex-1 sm:flex-none">
        <label class="mb-1 block text-xs font-semibold text-slate-500 uppercase">Região</label>
        <select
          v-model="filtro.regiaoId"
          class="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 outline-none focus:border-amber-500"
        >
          <option value="">Todas as regiões</option>
          <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
        </select>
      </div>
      <button
        type="submit"
        :disabled="carregando"
        class="inline-flex items-center gap-2 rounded-xl bg-amber-500 px-4 py-2 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-50"
      >
        <RefreshCw class="h-4 w-4" :class="{ 'animate-spin': carregando }" />
        Atualizar
      </button>
    </form>

    <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <div v-if="carregando && !painel" class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <SkeletonCard :linhas="2" />
      <SkeletonCard :linhas="2" />
      <SkeletonCard :linhas="2" />
      <SkeletonCard :linhas="2" />
    </div>

    <template v-if="painel">
      <!-- KPIs -->
      <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <KpiCard rotulo="Cotações no período" :valor="painel.totalCotacoes" destaque="amber">
          <template #icone><FileText class="h-5 w-5" /></template>
        </KpiCard>
        <KpiCard rotulo="Propostas por cotação" :valor="numero(painel.mediaPropostasPorCotacao)" destaque="teal">
          <template #icone><Layers class="h-5 w-5" /></template>
        </KpiCard>
        <KpiCard
          rotulo="Taxa de conversão"
          :valor="painel.taxaConversao === null ? '—' : numero(painel.taxaConversao) + '%'"
          subtitulo="concluídas ÷ finalizadas"
          destaque="emerald"
        >
          <template #icone><TrendingUp class="h-5 w-5" /></template>
        </KpiCard>
        <KpiCard
          rotulo="Posição média escolhida"
          :valor="painel.posicaoMediaEscolhida === null ? '—' : numero(painel.posicaoMediaEscolhida) + 'º'"
          subtitulo="no ranking da indicação"
          destaque="slate"
        >
          <template #icone><Award class="h-5 w-5" /></template>
        </KpiCard>
      </div>

      <!-- Gráfico + Tabelas resumo -->
      <div class="grid grid-cols-1 gap-5 lg:grid-cols-12">
        <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs lg:col-span-7">
          <h2 class="mb-4 text-base font-bold text-slate-900">Cotações por mês e situação</h2>
          <EmptyState v-if="!painel.cotacoesPorMes.length" titulo="Sem cotações no período" descricao="Amplie o intervalo de datas para visualizar a evolução mensal." />
          <Grafico v-else :configuracao="graficoMeses" descricao="Quantidade de cotações por mês, por situação" />
        </section>

        <section class="space-y-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs lg:col-span-5">
          <div>
            <h2 class="mb-3 text-base font-bold text-slate-900">Distribuição por situação</h2>
            <div class="divide-y divide-slate-100">
              <div v-for="(r, s) in rotulos.situacaoCotacao" :key="s" class="flex items-center justify-between py-2.5 text-sm">
                <StatusBadge :tipo="s" :texto="r" />
                <span class="font-bold text-slate-900">{{ painel.totalPorSituacao[s] ?? 0 }}</span>
              </div>
            </div>
          </div>

          <div class="border-t border-slate-100 pt-4">
            <h2 class="mb-3 text-base font-bold text-slate-900">Desempenho por região</h2>
            <p v-if="!painel.mediaPropostasPorRegiao.length" class="text-sm text-slate-500">Sem dados no período.</p>
            <div v-else class="overflow-x-auto">
              <table class="w-full border-collapse text-left text-sm">
                <thead>
                  <tr class="border-b border-slate-200 text-xs font-semibold text-slate-500 uppercase">
                    <th class="py-2">Região</th>
                    <th class="py-2 text-right">Cotações</th>
                    <th class="py-2 text-right">Prop./cotação</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="r in painel.mediaPropostasPorRegiao" :key="r.regiaoId">
                    <td class="py-2 font-medium text-slate-800">{{ r.cidade }}/{{ r.uf }}</td>
                    <td class="py-2 text-right font-semibold text-slate-900">{{ r.cotacoes }}</td>
                    <td class="py-2 text-right text-teal-700 font-semibold">{{ numero(r.mediaPropostas) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </div>

      <p class="text-right text-xs text-slate-400">Calculado em {{ dataHora(painel.geradoEm) }}.</p>
    </template>
  </div>
</template>
