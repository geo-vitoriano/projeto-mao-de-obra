<script setup>
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft, PlusCircle, Trash2, AlertCircle, Info, MapPin, Ruler, Calendar } from 'lucide-vue-next'
import { api, query } from '../../api'
import { moeda, numero, data, dataHora, rotulos, pagamento, diasAFrente } from '../../formatos'
import { mostrarToast } from '../../toast'
import StatusBadge from '../../components/StatusBadge.vue'
import EmptyState from '../../components/EmptyState.vue'
import SkeletonCard from '../../components/SkeletonCard.vue'
import ModalConfirmacao from '../../components/ModalConfirmacao.vue'

const props = defineProps({ id: { type: String, required: true } })

const cotacao = ref(null)
const propostas = ref([])
const empresas = ref([])
const erro = ref('')
const carregando = ref(true)
const ocupado = ref(false)
const propostaParaRetirar = ref(null)

const vazio = () => ({
  empresaId: '',
  precoMaterial: '',
  precoMaoDeObra: '',
  prazoConclusaoDias: '',
  tipo: 'A_VISTA',
  percentualEntrada: 20,
  numeroParcelas: 10,
  comJuros: false,
  marcas: '',
  validadeAte: diasAFrente(30),
  observacoes: ''
})
const form = ref(vazio())

const podeRegistrar = computed(() => cotacao.value?.situacao === 'ABERTA' && !cotacao.value?.prazoPropostasEncerrado)
const comPreferencias = computed(() => {
  const p = cotacao.value?.preferencias
  if (!p) return ''
  const partes = []
  if (p.marcas?.length) partes.push(`marcas: ${p.marcas.join(', ')}`)
  if (p.prazoMaximoObraDias) partes.push(`até ${p.prazoMaximoObraDias} dias`)
  if (p.formaPagamento) partes.push(rotulos.tipoPagamento[p.formaPagamento].toLowerCase())
  return partes.join(' · ')
})

async function carregar() {
  carregando.value = true
  try {
    cotacao.value = await api.get(`/admin/cotacoes/${props.id}`)
    propostas.value = await api.get(`/admin/cotacoes/${props.id}/propostas`)
    empresas.value = (await api.get('/admin/empresas' + query({ regiaoId: cotacao.value.regiao.id, ativa: true, size: 100 }))).conteudo
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}

function pagamentoDoFormulario(f) {
  if (f.tipo === 'A_VISTA') return { tipo: 'A_VISTA', percentualEntrada: 100, numeroParcelas: 1, comJuros: false }
  if (f.tipo === 'PARCELADO') return { tipo: 'PARCELADO', percentualEntrada: 0, numeroParcelas: Number(f.numeroParcelas), comJuros: f.comJuros }
  return { tipo: f.tipo, percentualEntrada: Number(f.percentualEntrada), numeroParcelas: Number(f.numeroParcelas), comJuros: f.comJuros }
}

async function registrar() {
  erro.value = ''
  ocupado.value = true
  const f = form.value
  try {
    const p = await api.post(`/admin/cotacoes/${props.id}/propostas`, {
      empresaId: Number(f.empresaId),
      precoMaterial: Number(f.precoMaterial),
      precoMaoDeObra: Number(f.precoMaoDeObra),
      prazoConclusaoDias: Number(f.prazoConclusaoDias),
      pagamento: pagamentoDoFormulario(f),
      marcas: f.marcas.split(',').map((m) => m.trim()).filter(Boolean),
      validadeAte: f.validadeAte,
      observacoes: f.observacoes || null
    })
    mostrarToast(`Proposta de ${p.empresa.nomeFantasia} registrada (${moeda(p.precoTotal)}).`, 'sucesso')
    form.value = vazio()
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
  } finally {
    ocupado.value = false
  }
}

async function confirmarRetirada() {
  if (!propostaParaRetirar.value) return
  erro.value = ''
  ocupado.value = true
  try {
    await api.delete(`/admin/propostas/${propostaParaRetirar.value.id}`)
    mostrarToast('Proposta retirada do ranking.', 'info')
    propostaParaRetirar.value = null
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
  } finally {
    ocupado.value = false
  }
}

onMounted(carregar)
</script>

<template>
  <div class="space-y-6">
    <SkeletonCard v-if="carregando && !cotacao" :linhas="4" />

    <div v-else-if="erro && !cotacao" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
      <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
      <span>{{ erro }}</span>
    </div>

    <template v-if="cotacao">
      <div>
        <RouterLink to="/admin/cotacoes" class="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-800">
          <ArrowLeft class="h-3.5 w-3.5" />
          Voltar para cotações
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
          <span class="inline-flex items-center gap-1"><Calendar class="h-3.5 w-3.5" /> Até {{ dataHora(cotacao.prazoPropostasAte) }}</span>
        </div>
        <p v-if="comPreferencias" class="mt-2 inline-flex items-center gap-1.5 rounded-lg bg-teal-50 px-3 py-1 text-xs font-medium text-teal-800">
          Preferências do cliente: {{ comPreferencias }}
        </p>
      </div>

      <section class="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
        <h2 class="text-xs font-semibold tracking-wide text-slate-500 uppercase">Descrição da solicitação</h2>
        <p class="mt-2 text-sm leading-relaxed whitespace-pre-line text-slate-700">{{ cotacao.descricao }}</p>
      </section>

      <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
        <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
        <span>{{ erro }}</span>
      </div>

      <!-- Formulário de registro de proposta -->
      <section v-if="podeRegistrar" class="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div class="mb-5">
          <h2 class="flex items-center gap-2 text-base font-bold text-slate-900">
            <PlusCircle class="h-4.5 w-4.5 text-amber-600" />
            Registrar proposta
          </h2>
          <p class="mt-0.5 text-xs text-slate-500">Uma nova proposta da mesma empresa substitui automaticamente a anterior.</p>
        </div>

        <form class="space-y-4" @submit.prevent="registrar">
          <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Empresa</label>
              <select
                v-model="form.empresaId"
                required
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              >
                <option value="" disabled>Selecione uma empresa</option>
                <option v-for="e in empresas" :key="e.id" :value="e.id">{{ e.nomeFantasia }}</option>
              </select>
            </div>

            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Preço do material (R$)</label>
              <input
                v-model="form.precoMaterial"
                type="number"
                min="0"
                step="0.01"
                required
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Preço da mão de obra (R$)</label>
              <input
                v-model="form.precoMaoDeObra"
                type="number"
                min="0.01"
                step="0.01"
                required
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Prazo de conclusão (dias)</label>
              <input
                v-model="form.prazoConclusaoDias"
                type="number"
                min="1"
                max="1095"
                required
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Forma de pagamento</label>
              <select
                v-model="form.tipo"
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              >
                <option v-for="(r, v) in rotulos.tipoPagamento" :key="v" :value="v">{{ r }}</option>
              </select>
            </div>

            <div v-if="form.tipo === 'ENTRADA_MAIS_PARCELAS'">
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Entrada (%)</label>
              <input
                v-model="form.percentualEntrada"
                type="number"
                min="1"
                max="99"
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>

            <div v-if="form.tipo !== 'A_VISTA'">
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Parcelas</label>
              <input
                v-model="form.numeroParcelas"
                type="number"
                :min="form.tipo === 'PARCELADO' ? 2 : 1"
                max="60"
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>

            <div v-if="form.tipo !== 'A_VISTA'" class="flex items-end pb-2.5">
              <label class="inline-flex items-center gap-2 text-sm font-medium text-slate-700">
                <input v-model="form.comJuros" type="checkbox" class="h-4 w-4 rounded border-slate-300 text-amber-600 focus:ring-amber-500" />
                Com juros
              </label>
            </div>

            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Marcas dos materiais</label>
              <input
                v-model="form.marcas"
                placeholder="Ex.: Tigre, Portobello"
                required
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-sm font-medium text-slate-700">Válida até</label>
              <input
                v-model="form.validadeAte"
                type="date"
                required
                class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              />
            </div>
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Observações (opcional)</label>
            <textarea
              v-model="form.observacoes"
              rows="2"
              maxlength="1000"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>

          <div class="flex justify-end">
            <button
              type="submit"
              :disabled="ocupado"
              class="inline-flex items-center gap-2 rounded-xl bg-amber-500 px-5 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-50"
            >
              <PlusCircle class="h-4 w-4" />
              {{ ocupado ? 'Salvando…' : 'Registrar proposta' }}
            </button>
          </div>
        </form>
      </section>

      <div v-else class="flex items-start gap-2.5 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3.5 text-sm text-amber-900">
        <Info class="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
        <span>
          Esta cotação não aceita novas propostas ({{
            cotacao.situacao === 'ABERTA' ? 'prazo encerrado' : rotulos.situacaoCotacao[cotacao.situacao].toLowerCase()
          }}).
        </span>
      </div>

      <!-- Lista de propostas -->
      <section class="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
        <div class="border-b border-slate-100 px-5 py-4">
          <h2 class="text-base font-bold text-slate-900">Propostas registradas ({{ propostas.length }})</h2>
        </div>

        <div v-if="!propostas.length" class="p-6">
          <EmptyState
            titulo="Nenhuma proposta registrada"
            descricao="Use o formulário acima para registrar os orçamentos das empresas desta região."
          />
        </div>

        <div v-else class="overflow-x-auto">
          <table class="w-full min-w-[740px] border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                <th class="px-5 py-3">Empresa</th>
                <th class="px-4 py-3 text-right">Preço total</th>
                <th class="px-4 py-3 text-right">Prazo</th>
                <th class="px-4 py-3">Pagamento</th>
                <th class="px-4 py-3">Marcas</th>
                <th class="px-4 py-3">Validade</th>
                <th class="px-4 py-3">Situação</th>
                <th class="px-5 py-3 text-right">Ação</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="p in propostas" :key="p.id" class="hover:bg-slate-50/80">
                <td class="px-5 py-3.5 font-semibold text-slate-900">{{ p.empresa.nomeFantasia }}</td>
                <td class="px-4 py-3.5 text-right font-bold text-slate-900">{{ moeda(p.precoTotal) }}</td>
                <td class="px-4 py-3.5 text-right text-slate-700">{{ p.prazoConclusaoDias }} dias</td>
                <td class="px-4 py-3.5 text-slate-600">{{ pagamento(p.pagamento) }}</td>
                <td class="px-4 py-3.5 text-xs text-slate-600">{{ p.marcas.join(', ') }}</td>
                <td class="px-4 py-3.5 whitespace-nowrap text-slate-600">
                  {{ data(p.validadeAte) }}
                  <StatusBadge v-if="p.vencida" tipo="VENCIDA" texto="Vencida" class="ml-1" />
                </td>
                <td class="px-4 py-3.5">
                  <StatusBadge :tipo="p.situacao" :texto="rotulos.situacaoProposta[p.situacao]" />
                </td>
                <td class="px-5 py-3.5 text-right">
                  <button
                    v-if="p.situacao === 'ATIVA' && cotacao.situacao === 'ABERTA'"
                    type="button"
                    class="inline-flex items-center gap-1 rounded-lg border border-rose-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-rose-700 transition hover:bg-rose-50"
                    @click="propostaParaRetirar = p"
                  >
                    <Trash2 class="h-3.5 w-3.5" />
                    Retirar
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>

    <ModalConfirmacao
      :aberto="Boolean(propostaParaRetirar)"
      titulo="Retirar proposta?"
      :descricao="
        propostaParaRetirar
          ? `Deseja retirar a proposta de ${propostaParaRetirar.empresa.nomeFantasia}? Ela sairá do ranking mas permanecerá no histórico.`
          : ''
      "
      texto-confirmar="Retirar proposta"
      variante="perigo"
      :ocupado="ocupado"
      @confirmar="confirmarRetirada"
      @cancelar="propostaParaRetirar = null"
    />
  </div>
</template>
