<script setup>
import { computed, onMounted, ref } from 'vue'
import { MapPin, PlusCircle, AlertCircle } from 'lucide-vue-next'
import { api } from '../../api'
import { UFS } from '../../formatos'
import { mostrarToast } from '../../toast'
import StatusBadge from '../../components/StatusBadge.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'

const regioes = ref([])
const form = ref({ cidade: '', uf: 'CE' })
const erro = ref('')
const carregando = ref(true)
const ocupado = ref(false)
const busca = ref('')
const empresasPorRegiao = ref({})
const regioesFiltradas = computed(() => regioes.value.filter((r) => !busca.value || `${r.cidade}/${r.uf}`.toLowerCase().includes(busca.value.toLowerCase())))
async function renomear(r) {
  const cidade = window.prompt('Novo nome da cidade:', r.cidade)
  if (!cidade || cidade.trim() === r.cidade) return
  try {
    await api.put(`/admin/regioes/${r.id}`, { cidade: cidade.trim(), uf: r.uf })
    mostrarToast('Região renomeada.', 'sucesso')
    await carregar()
  } catch (e) { erro.value = e.message; mostrarToast(e.message, 'erro') }
}

async function carregar() {
  carregando.value = true
  try {
    const [regs, emps] = await Promise.all([api.get('/admin/regioes?size=100'), api.get('/admin/empresas?size=100')])
    regioes.value = regs.conteudo
    const contagem = {}
    for (const e of emps.conteudo || []) for (const r of e.regioes || []) contagem[r.id] = (contagem[r.id] || 0) + 1
    empresasPorRegiao.value = contagem
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}

async function criar() {
  erro.value = ''
  ocupado.value = true
  try {
    const r = await api.post('/admin/regioes', form.value)
    mostrarToast(`Região ${r.cidade}/${r.uf} cadastrada!`, 'sucesso')
    form.value.cidade = ''
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
  } finally {
    ocupado.value = false
  }
}

async function alternar(r) {
  erro.value = ''
  try {
    await api.patch(`/admin/regioes/${r.id}/situacao`, { ativa: !r.ativa })
    mostrarToast(`Região ${r.cidade}/${r.uf} ${r.ativa ? 'desativada' : 'ativada'}.`, 'info')
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
  }
}

onMounted(carregar)
</script>

<template>
  <div class="space-y-6">
    <div>
      <h1 class="text-2xl font-bold tracking-tight text-slate-900">Regiões atendidas</h1>
      <p class="mt-1 text-sm text-slate-500">Cidades onde as empresas atuam. A região define quem recebe cada cotação.</p>
    </div>

    <!-- Cadastro -->
    <section class="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
      <h2 class="mb-4 flex items-center gap-2 text-base font-bold text-slate-900">
        <PlusCircle class="h-4.5 w-4.5 text-amber-600" />
        Nova região
      </h2>
      <form class="flex flex-col gap-4 sm:flex-row sm:items-end" @submit.prevent="criar">
        <div class="flex-1">
          <label class="mb-1.5 block text-sm font-medium text-slate-700">Cidade</label>
          <input
            v-model="form.cidade"
            maxlength="100"
            required
            placeholder="Ex.: Fortaleza"
            class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
        <div class="w-full sm:w-28">
          <label class="mb-1.5 block text-sm font-medium text-slate-700">UF</label>
          <select
            v-model="form.uf"
            class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          >
            <option v-for="uf in UFS" :key="uf" :value="uf">{{ uf }}</option>
          </select>
        </div>
        <button
          type="submit"
          :disabled="ocupado"
          class="inline-flex items-center justify-center gap-2 rounded-xl bg-amber-500 px-5 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-50"
        >
          <PlusCircle class="h-4 w-4" />
          {{ ocupado ? 'Salvando…' : 'Cadastrar' }}
        </button>
      </form>
    </section>

    <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <SkeletonCard v-if="carregando" :linhas="3" />

    <EmptyState
      v-else-if="!regioesFiltradas.length"
      titulo="Nenhuma região cadastrada"
      descricao="Cadastre as cidades atendidas acima para habilitar empresas e cotações."
    >
      <template #icone><MapPin class="h-6 w-6" /></template>
    </EmptyState>

    <section v-else class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <div class="overflow-x-auto">
        <table class="w-full border-collapse text-left text-sm">
          <thead>
            <tr class="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
              <th class="px-5 py-3.5">Cidade</th>
              <th class="px-4 py-3.5">UF</th>
              <th class="px-4 py-3.5">Situação</th>
              <th class="px-5 py-3.5 text-right">Ação</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="r in regioesFiltradas" :key="r.id" class="hover:bg-slate-50/80">
              <td class="px-5 py-3.5 font-semibold text-slate-900">{{ r.cidade }}</td>
              <td class="px-4 py-3.5 font-medium text-slate-600">{{ r.uf }}</td>
              <td class="px-4 py-3.5">
                <StatusBadge :tipo="r.ativa ? 'ATIVA' : 'INATIVA'" :texto="r.ativa ? 'Ativa' : 'Inativa'" />
              </td>
              <td class="px-5 py-3.5 text-right">
                <button type="button" class="mr-3 text-sm font-medium text-slate-600 hover:text-slate-900" @click="renomear(r)">Renomear</button>
                <button
                  type="button"
                  class="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
                  @click="alternar(r)"
                >
                  {{ r.ativa ? 'Desativar' : 'Ativar' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
