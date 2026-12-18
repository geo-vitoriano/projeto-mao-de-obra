<script setup>
import { computed, onMounted, ref } from 'vue'
import { FileText, Filter, ArrowRight, AlertCircle, PlusCircle } from 'lucide-vue-next'
import { api, query } from '../../api'
import { rotulos, dataHora } from '../../formatos'
import StatusBadge from '../../components/StatusBadge.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'

const cotacoes = ref([])
const situacao = ref('ABERTA')
const erro = ref('')
const carregando = ref(true)
const busca = ref('')
const regiaoId = ref('')
const regioes = ref([])
const cotacoesFiltradas = computed(() => cotacoes.value.filter((c) => {
  const texto = `${c.id} ${c.descricao || ''} ${c.clienteNome || ''} ${c.regiao?.cidade || ''} ${c.tipoServico || ''}`.toLowerCase()
  return (!busca.value || texto.includes(busca.value.toLowerCase())) && (!regiaoId.value || c.regiao?.id === Number(regiaoId.value))
}))

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    const [lista, regs] = await Promise.all([
      api.get('/admin/cotacoes' + query({ situacao: situacao.value, size: 100 })),
      api.get('/regioes'),
    ])
    cotacoes.value = lista.conteudo
    regioes.value = regs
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
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">Cotações recebidas</h1>
        <p class="mt-1 text-sm text-slate-500">Crie uma nova cotação ou abra uma existente para registrar propostas, sugerir e concluir.</p>
      </div>
      <RouterLink
        to="/admin/cotacoes/nova"
        class="inline-flex items-center justify-center gap-2 rounded-xl bg-amber-500 px-4 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400"
      >
        <PlusCircle class="h-4.5 w-4.5" />
        Nova cotação
      </RouterLink>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs">
      <div class="flex items-center gap-3">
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
          <input v-model="busca" type="search" placeholder="Buscar por descrição, cliente ou região" class="rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <select v-model="regiaoId" class="rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option value="">Todas as regiões</option>
            <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
          </select>
      </div>
      <span v-if="!carregando" class="text-xs font-medium text-slate-500">
        {{ cotacoes.length }} {{ cotacoes.length === 1 ? 'cotação' : 'cotações' }}
      </span>
    </div>

    <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <SkeletonCard v-else-if="carregando" :linhas="4" />

    <EmptyState
      v-else-if="!cotacoesFiltradas.length"
      titulo="Nenhuma cotação nesta situação"
      descricao="Altere o filtro acima ou aguarde novas solicitações dos clientes."
    >
      <template #icone><FileText class="h-6 w-6" /></template>
    </EmptyState>

    <div v-else class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full min-w-[680px] border-collapse text-left text-sm">
          <thead>
            <tr class="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
              <th class="px-5 py-3.5">#</th>
              <th class="px-4 py-3.5">Serviço</th>
              <th class="px-4 py-3.5">Região</th>
              <th class="px-4 py-3.5">Situação</th>
              <th class="px-4 py-3.5">Propostas até</th>
              <th class="px-4 py-3.5">Criada em</th>
              <th class="px-5 py-3.5 text-right">Ação</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="c in cotacoesFiltradas" :key="c.id" class="transition hover:bg-slate-50/80">
              <td class="px-5 py-3.5 font-bold text-slate-900">#{{ c.id }}</td>
              <td class="px-4 py-3.5 font-medium text-slate-800">
                {{ rotulos.tipoServico[c.tipoServico] }} · {{ rotulos.tipoImovel[c.tipoImovel] }}
              </td>
              <td class="px-4 py-3.5 text-slate-600">{{ c.regiao.cidade }}/{{ c.regiao.uf }}</td>
              <td class="px-4 py-3.5">
                <StatusBadge :tipo="c.situacao" :texto="rotulos.situacaoCotacao[c.situacao]" />
              </td>
              <td class="px-4 py-3.5 text-slate-600">{{ dataHora(c.prazoPropostasAte) }}</td>
              <td class="px-4 py-3.5 text-xs text-slate-500">{{ dataHora(c.criadoEm) }}</td>
              <td class="px-5 py-3.5 text-right">
                <RouterLink
                  :to="`/admin/cotacoes/${c.id}`"
                  class="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-amber-500 hover:text-slate-950"
                >
                  Propostas
                  <ArrowRight class="h-3.5 w-3.5" />
                </RouterLink>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
