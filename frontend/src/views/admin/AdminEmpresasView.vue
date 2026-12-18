<script setup>
import { onMounted, ref } from 'vue'
import { Building2, PlusCircle, Search, AlertCircle, Info } from 'lucide-vue-next'
import { api, query } from '../../api'
import { mostrarToast } from '../../toast'
import StatusBadge from '../../components/StatusBadge.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'

const empresas = ref([])
const regioes = ref([])
const filtro = ref({ termo: '', regiaoId: '', ativa: '' })
const vazio = () => ({ razaoSocial: '', nomeFantasia: '', cnpj: '', email: '', telefone: '', regiaoIds: [] })
const form = ref(vazio())
const erro = ref('')
const carregando = ref(true)
const mostrarForm = ref(false)
const ocupado = ref(false)

const cnpjFormatado = (c) => c.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5')

async function carregar() {
  carregando.value = true
  try {
    empresas.value = (await api.get('/admin/empresas' + query({ ...filtro.value, size: 100 }))).conteudo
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
    const e = await api.post('/admin/empresas', form.value)
    mostrarToast(`Empresa ${e.nomeFantasia} cadastrada!`, 'sucesso')
    form.value = vazio()
    mostrarForm.value = false
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
  } finally {
    ocupado.value = false
  }
}

async function alternar(e) {
  erro.value = ''
  try {
    await api.patch(`/admin/empresas/${e.id}/situacao`, { ativa: !e.ativa })
    mostrarToast(`Empresa ${e.nomeFantasia} ${e.ativa ? 'desativada' : 'ativada'}.`, 'info')
    await carregar()
  } catch (err) {
    erro.value = err.message
    mostrarToast(err.message, 'erro')
  }
}

onMounted(async () => {
  try {
    regioes.value = await api.get('/regioes')
  } catch (e) {
    erro.value = e.message
  }
  await carregar()
})
</script>

<template>
  <div class="space-y-6">
    <div>
      <h1 class="text-2xl font-bold tracking-tight text-slate-900">Empresas parceiras</h1>
      <p class="mt-1 text-sm text-slate-500">Empresas ativas recebem as cotações das regiões onde atuam.</p>
    </div>

    <!-- Cadastro -->
    <div class="flex justify-end"><button type="button" class="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700" @click="mostrarForm = true">Nova empresa</button></div>
      <div v-if="mostrarForm" class="fixed inset-0 z-50 overflow-y-auto bg-slate-900/50 p-4" @click.self="mostrarForm = false">
      <section class="mx-auto max-w-4xl rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
      <h2 class="mb-4 flex items-center gap-2 text-base font-bold text-slate-900">
        <PlusCircle class="h-4.5 w-4.5 text-amber-600" />
        Cadastrar nova empresa
      </h2>
        <div class="mb-4 flex justify-end"><button type="button" class="text-sm font-medium text-slate-500 hover:text-slate-700" @click="mostrarForm = false">Fechar</button></div>

      <div v-if="!carregando && !regioes.length" class="mb-4 flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
        <Info class="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
        <span>
          Cadastre pelo menos uma região antes:
          <RouterLink to="/admin/regioes" class="font-semibold underline">Ir para Regiões</RouterLink>.
        </span>
      </div>

      <form class="space-y-4" @submit.prevent="criar">
        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Razão social</label>
            <input
              v-model="form.razaoSocial"
              maxlength="150"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Nome fantasia</label>
            <input
              v-model="form.nomeFantasia"
              maxlength="150"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">CNPJ</label>
            <input
              v-model="form.cnpj"
              placeholder="11.222.333/0001-81"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">E-mail</label>
            <input
              v-model="form.email"
              type="email"
              maxlength="160"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Telefone</label>
            <input
              v-model="form.telefone"
              placeholder="(85) 99999-0000"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>
        </div>

        <fieldset class="rounded-xl border border-slate-200 bg-slate-50/70 p-4">
          <legend class="px-1.5 text-xs font-semibold tracking-wide text-slate-600 uppercase">Regiões de atuação</legend>
          <div class="mt-2 flex flex-wrap gap-3">
            <label
              v-for="r in regioes"
              :key="r.id"
              class="inline-flex items-center gap-2 rounded-lg border bg-white px-3 py-1.5 text-sm font-medium transition"
              :class="form.regiaoIds.includes(r.id) ? 'border-amber-500 bg-amber-50 text-amber-900' : 'border-slate-200 text-slate-700'"
            >
              <input v-model="form.regiaoIds" type="checkbox" :value="r.id" class="h-4 w-4 rounded border-slate-300 text-amber-600" />
              {{ r.cidade }}/{{ r.uf }}
            </label>
          </div>
        </fieldset>

        <div class="flex justify-end">
          <button
            type="submit"
            :disabled="ocupado || !form.regiaoIds.length"
            class="inline-flex items-center gap-2 rounded-xl bg-amber-500 px-5 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-50"
          >
            <PlusCircle class="h-4 w-4" />
            {{ ocupado ? 'Cadastrando…' : 'Cadastrar empresa' }}
          </button>
        </div>
      </form>
    </section>
      </div>

    <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <!-- Filtros + Listagem -->
    <section class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <div class="flex flex-wrap items-center gap-3 border-b border-slate-100 p-4">
        <div class="relative min-w-[200px] flex-1">
          <Search class="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            v-model="filtro.termo"
            placeholder="Buscar por nome ou CNPJ"
            class="w-full rounded-xl border border-slate-300 bg-white py-2 pr-3 pl-9 text-sm text-slate-900 outline-none focus:border-amber-500"
            @keyup.enter="carregar"
          />
        </div>
        <select
          v-model="filtro.regiaoId"
          class="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 outline-none focus:border-amber-500"
          @change="carregar"
        >
          <option value="">Todas as regiões</option>
          <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
        </select>
        <select
          v-model="filtro.ativa"
          class="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 outline-none focus:border-amber-500"
          @change="carregar"
        >
          <option value="">Ativas e inativas</option>
          <option value="true">Ativas</option>
          <option value="false">Inativas</option>
        </select>
        <button
          type="button"
          class="rounded-xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-800"
          @click="carregar"
        >
          Buscar
        </button>
      </div>

      <div v-if="carregando" class="p-4"><SkeletonCard :linhas="3" /></div>

      <div v-else-if="!empresas.length" class="p-6">
        <EmptyState titulo="Nenhuma empresa encontrada" descricao="Cadastre empresas parceiras ou ajuste os filtros de busca.">
          <template #icone><Building2 class="h-6 w-6" /></template>
        </EmptyState>
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full min-w-[740px] border-collapse text-left text-sm">
          <thead>
            <tr class="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
              <th class="px-5 py-3">Empresa</th>
              <th class="px-4 py-3">CNPJ</th>
              <th class="px-4 py-3">Contato</th>
              <th class="px-4 py-3">Regiões</th>
              <th class="px-4 py-3">Situação</th>
              <th class="px-5 py-3 text-right">Ação</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="e in empresas" :key="e.id" class="hover:bg-slate-50/80">
              <td class="px-5 py-3.5">
                <p class="font-semibold text-slate-900">{{ e.nomeFantasia }}</p>
                <p class="text-xs text-slate-500">{{ e.razaoSocial }}</p>
              </td>
              <td class="px-4 py-3.5 whitespace-nowrap font-mono text-xs text-slate-600">{{ cnpjFormatado(e.cnpj) }}</td>
              <td class="px-4 py-3.5 text-xs text-slate-600">
                <p>{{ e.email }}</p>
                <p class="text-slate-500">{{ e.telefone }}</p>
              </td>
              <td class="px-4 py-3.5 text-xs text-slate-600">{{ e.regioes.map((r) => `${r.cidade}/${r.uf}`).join(', ') }}</td>
              <td class="px-4 py-3.5">
                <StatusBadge :tipo="e.ativa ? 'ATIVA' : 'INATIVA'" :texto="e.ativa ? 'Ativa' : 'Inativa'" />
              </td>
              <td class="px-5 py-3.5 text-right">
                <button
                  type="button"
                  class="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-100"
                  @click="alternar(e)"
                >
                  {{ e.ativa ? 'Desativar' : 'Ativar' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
