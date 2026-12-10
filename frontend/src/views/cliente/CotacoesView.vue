<script setup>
import { computed, onMounted, ref } from 'vue'
import { Plus, FileText, MapPin, Calendar, ArrowRight, Filter, AlertCircle } from 'lucide-vue-next'
import { api, query } from '../../api'
import { rotulos, dataHora } from '../../formatos'
import StatusBadge from '../../components/StatusBadge.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'

const cotacoes = ref([])
const situacao = ref('')
const erro = ref('')
const carregando = ref(true)

const totalAbertas = computed(() => cotacoes.value.filter((c) => c.situacao === 'ABERTA').length)
const totalConcluidas = computed(() => cotacoes.value.filter((c) => c.situacao === 'CONCLUIDA').length)

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    cotacoes.value = (await api.get('/cotacoes' + query({ situacao: situacao.value, size: 100 }))).conteudo
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}

onMounted(carregar)
</script>

<template>
  <div class="space-y-6">
    <!-- Cabeçalho -->
    <div class="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">Minhas cotações</h1>
        <p class="mt-1 text-sm text-slate-500">Acompanhe as propostas recebidas, compare os critérios e escolha a melhor empresa.</p>
      </div>
      <RouterLink
        to="/cotacoes/nova"
        class="inline-flex items-center justify-center gap-2 rounded-xl bg-amber-500 px-4 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400"
      >
        <Plus class="h-4 w-4" />
        Nova cotação
      </RouterLink>
    </div>

    <!-- Barra de filtro e resumo -->
    <div class="flex flex-col gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs sm:flex-row sm:items-center sm:justify-between">
      <div class="flex flex-wrap items-center gap-3">
        <span class="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 uppercase">
          <Filter class="h-3.5 w-3.5" />
          Situação
        </span>
        <select
          v-model="situacao"
          class="rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-800 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          @change="carregar"
        >
          <option value="">Todas</option>
          <option v-for="(r, s) in rotulos.situacaoCotacao" :key="s" :value="s">{{ r }}</option>
        </select>
      </div>
      <div v-if="!carregando && cotacoes.length" class="flex flex-wrap items-center gap-4 text-xs text-slate-500">
        <span><strong class="text-slate-900">{{ cotacoes.length }}</strong> exibidas</span>
        <span><strong class="text-amber-600">{{ totalAbertas }}</strong> abertas</span>
        <span><strong class="text-emerald-600">{{ totalConcluidas }}</strong> concluídas</span>
      </div>
    </div>

    <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <div v-else-if="carregando" class="grid grid-cols-1 gap-4 md:grid-cols-2">
      <SkeletonCard :linhas="3" />
      <SkeletonCard :linhas="3" />
    </div>

    <EmptyState
      v-else-if="!cotacoes.length"
      titulo="Nenhuma cotação encontrada"
      descricao="Crie sua primeira cotação para receber propostas das empresas ativas na sua região."
    >
      <template #icone><FileText class="h-6 w-6" /></template>
      <template #acao>
        <RouterLink
          to="/cotacoes/nova"
          class="inline-flex items-center gap-2 rounded-xl bg-amber-500 px-4 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400"
        >
          <Plus class="h-4 w-4" />
          Solicitar primeira cotação
        </RouterLink>
      </template>
    </EmptyState>

    <!-- Lista de cotações em cards responsivos -->
    <div v-else class="grid grid-cols-1 gap-4 md:grid-cols-2">
      <RouterLink
        v-for="c in cotacoes"
        :key="c.id"
        :to="`/cotacoes/${c.id}`"
        class="group flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs transition hover:border-amber-400 hover:shadow-md"
      >
        <div>
          <div class="flex items-start justify-between gap-3">
            <div class="flex items-center gap-2">
              <span class="rounded-lg bg-slate-100 px-2 py-0.5 text-xs font-bold text-slate-700">#{{ c.id }}</span>
              <StatusBadge :tipo="c.situacao" :texto="rotulos.situacaoCotacao[c.situacao]" />
            </div>
            <span class="inline-flex items-center gap-1 text-xs font-semibold text-teal-700 transition group-hover:translate-x-0.5">
              Ver propostas
              <ArrowRight class="h-3.5 w-3.5" />
            </span>
          </div>

          <h2 class="mt-3 text-base font-bold text-slate-900">
            {{ rotulos.tipoServico[c.tipoServico] }} · {{ rotulos.tipoImovel[c.tipoImovel] }}
          </h2>

          <div class="mt-3 flex flex-wrap items-center gap-x-4 gap-y-1.5 text-xs text-slate-500">
            <span class="inline-flex items-center gap-1">
              <MapPin class="h-3.5 w-3.5 text-slate-400" />
              {{ c.regiao.cidade }}/{{ c.regiao.uf }}
            </span>
            <span class="inline-flex items-center gap-1">
              <Calendar class="h-3.5 w-3.5 text-slate-400" />
              Propostas até {{ dataHora(c.prazoPropostasAte) }}
            </span>
          </div>
        </div>

        <div class="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-400">
          <span>Criada em {{ dataHora(c.criadoEm) }}</span>
        </div>
      </RouterLink>
    </div>
  </div>
</template>
