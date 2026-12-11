<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  ArrowLeft, PlusCircle, Trash2, AlertCircle, Info, MapPin, Ruler, Calendar, Sparkles, CheckCircle2, Award, Mail, MessageCircle
} from 'lucide-vue-next'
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

// Análise pela regra de indicação (spec 005) e conclusão pelo admin (RF-006-08)
const ranking = ref([])
const erroRanking = ref('')
const sugerida = ref(null)
const selecionadaId = ref(null)
const confirmandoConclusao = ref(false)

const CRITERIOS = { preco: 'Preço', prazo: 'Prazo', pagamento: 'Pagamento', marca: 'Marca' }
const pct = (nota0a1) => `${Math.round(Number(nota0a1 || 0) * 100)}%`

/** Resultado do ranking de cada proposta, pelo id; retiradas, substituídas e vencidas não entram. */
const rankingPorId = computed(() => new Map(ranking.value.map((r) => [r.propostaId, r])))
const temPropostasAtivas = computed(() => propostas.value.some((p) => p.situacao === 'ATIVA'))
/** Sugerir e Concluir aparecem em toda cotação aberta com proposta ativa; ficam bloqueados sem ranking. */
const mostrarAcoes = computed(() => cotacao.value?.situacao === 'ABERTA' && temPropostasAtivas.value)
const podeConcluir = computed(() => mostrarAcoes.value && ranking.value.length > 0)
const motivoSemSugestao = computed(() => {
  if (erroRanking.value) return 'Análise indisponível'
  if (!ranking.value.length) return 'Nenhuma proposta válida (todas vencidas ou retiradas)'
  return ''
})
const selecionada = computed(() => rankingPorId.value.get(selecionadaId.value) || null)
const escolhida = computed(() => propostas.value.find((p) => p.id === cotacao.value?.propostaEscolhidaId) || null)

function sugerir() {
  sugerida.value = ranking.value.find((r) => r.recomendada) || ranking.value[0]
  selecionadaId.value = sugerida.value.propostaId
  mostrarToast(`Sugestão: ${sugerida.value.empresa.nomeFantasia}, 1ª no ranking (nota ${numero(sugerida.value.notaFinal)}).`, 'info')
}

async function concluir() {
  const p = selecionada.value
  if (!p) return
  erro.value = ''
  ocupado.value = true
  try {
    const r = await api.post(`/admin/cotacoes/${props.id}/escolha`, { propostaId: p.propostaId })
    mostrarToast(
      `Cotação concluída com ${r.empresa.nomeFantasia} (${r.posicaoRanking}º no ranking). E-mail e notificação por WhatsApp enviados para a empresa vencedora e para o proprietário da obra.`,
      'sucesso'
    )
    confirmandoConclusao.value = false
    sugerida.value = null
    selecionadaId.value = null
    await carregar()
  } catch (e) {
    erro.value = e.message
    mostrarToast(e.message, 'erro')
    confirmandoConclusao.value = false
  } finally {
    ocupado.value = false
  }
}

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
  await carregarRanking()
}

/**
 * Busca a análise separada do resto: se falhar, a tela continua funcionando (registro e retirada
 * de propostas) e mostra por que Sugerir e Concluir estão indisponíveis.
 */
async function carregarRanking() {
  erroRanking.value = ''
  if (!cotacao.value || !temPropostasAtivas.value) {
    ranking.value = []
    return
  }
  try {
    ranking.value = await api.get(`/admin/cotacoes/${props.id}/ranking`)
  } catch (e) {
    ranking.value = []
    erroRanking.value =
      e.status === 404 || e.status === 405
        ? 'O backend em execução não tem a análise pela regra de indicação. Atualize a API para a versão mais recente.'
        : `Não foi possível analisar as propostas: ${e.message}`
  }
  // Se a proposta sugerida ou selecionada saiu do ranking (retirada, substituída), a sugestão é refeita
  if (sugerida.value && !rankingPorId.value.has(sugerida.value.propostaId)) sugerida.value = null
  if (!rankingPorId.value.has(selecionadaId.value)) selecionadaId.value = sugerida.value?.propostaId ?? null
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
        <div class="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 px-5 py-4">
          <div>
            <h2 class="text-base font-bold text-slate-900">Propostas registradas ({{ propostas.length }})</h2>
            <p v-if="ranking.length" class="mt-0.5 text-xs text-slate-500">
              Posição e nota calculadas pela regra de indicação, com os pesos do cliente.
            </p>
          </div>
          <div v-if="mostrarAcoes" class="flex flex-wrap gap-2">
            <button
              type="button"
              :disabled="ocupado || !podeConcluir"
              :title="motivoSemSugestao"
              class="inline-flex items-center gap-1.5 rounded-xl border border-teal-200 bg-teal-50 px-4 py-2 text-sm font-semibold text-teal-800 transition hover:bg-teal-100 disabled:opacity-50"
              @click="sugerir"
            >
              <Sparkles class="h-4 w-4" />
              Sugerir
            </button>
            <button
              type="button"
              :disabled="ocupado || !podeConcluir || !sugerida || !selecionada"
              :title="motivoSemSugestao || (sugerida ? '' : 'Clique em Sugerir primeiro')"
              class="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-xs transition hover:bg-emerald-500 disabled:cursor-not-allowed disabled:opacity-50"
              @click="confirmandoConclusao = true"
            >
              <CheckCircle2 class="h-4 w-4" />
              Concluir
            </button>
          </div>
        </div>

        <!-- Análise indisponível: explica por que Sugerir e Concluir estão bloqueados -->
        <div
          v-if="erroRanking && mostrarAcoes"
          class="flex items-start gap-2.5 border-b border-amber-100 bg-amber-50 px-5 py-3 text-sm text-amber-900"
        >
          <AlertCircle class="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
          <span>{{ erroRanking }}</span>
        </div>
        <p v-else-if="mostrarAcoes && podeConcluir && !sugerida" class="border-b border-slate-100 px-5 py-2.5 text-xs text-slate-500">
          Clique em <strong>Sugerir</strong> para ver a melhor proposta pela regra de indicação e liberar o botão <strong>Concluir</strong>.
        </p>

        <!-- Cotação concluída: proposta escolhida e aviso de notificações -->
        <div
          v-if="cotacao.situacao === 'CONCLUIDA' && escolhida"
          class="flex items-start gap-3 border-b border-emerald-200 bg-emerald-50 px-5 py-4 text-sm text-emerald-950"
        >
          <Award class="mt-0.5 h-5 w-5 shrink-0 text-emerald-600" />
          <div class="space-y-1">
            <p>
              Cotação concluída com <strong>{{ escolhida.empresa.nomeFantasia }}</strong>
              ({{ cotacao.posicaoRankingEscolhida }}º no ranking, {{ moeda(escolhida.precoTotal) }}).
            </p>
            <p class="flex flex-wrap items-center gap-1.5 text-xs font-medium text-emerald-800">
              <Mail class="h-3.5 w-3.5 shrink-0 text-emerald-600" />
              <MessageCircle class="h-3.5 w-3.5 shrink-0 text-emerald-600" />
              <span>
                E-mail e notificação por WhatsApp enviados para <strong>{{ escolhida.empresa.nomeFantasia }}</strong>
                (empresa vencedora da cotação) e para o <strong>proprietário da obra</strong>.
              </span>
            </p>
          </div>
        </div>

        <!-- Proposta sugerida pela regra -->
        <div v-if="sugerida && podeConcluir" class="border-b border-slate-100 bg-emerald-50/40 px-5 py-4">
          <div class="flex flex-wrap items-center gap-2">
            <Sparkles class="h-4 w-4 text-emerald-600" />
            <h3 class="text-sm font-bold text-slate-900">Proposta sugerida: {{ sugerida.empresa.nomeFantasia }}</h3>
            <StatusBadge tipo="RECOMENDADA" texto="1º no ranking" />
          </div>
          <p class="mt-1 text-xs text-slate-600">
            Nota final {{ numero(sugerida.notaFinal) }} de 100 · {{ moeda(sugerida.precoTotal) }} ·
            {{ sugerida.prazoConclusaoDias }} dias · {{ pagamento(sugerida.pagamento) }}
          </p>
          <div class="mt-3 grid max-w-2xl grid-cols-2 gap-2.5 sm:grid-cols-4">
            <div v-for="(rotulo, chave) in CRITERIOS" :key="chave" class="rounded-xl border border-slate-100 bg-white p-2.5">
              <div class="flex items-center justify-between text-[11px] font-medium text-slate-500">
                <span>{{ rotulo }} <span class="text-slate-400">(peso {{ numero(sugerida.pesos[chave]) }}%)</span></span>
                <span class="font-bold text-slate-800">{{ pct(sugerida.notas[chave]) }}</span>
              </div>
              <div class="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-200">
                <div class="h-full rounded-full bg-emerald-500" :style="{ width: pct(sugerida.notas[chave]) }" />
              </div>
            </div>
          </div>
          <p class="mt-3 text-xs text-slate-500">
            A sugerida já está selecionada. Para concluir com outra proposta válida, marque-a na tabela e clique em Concluir.
          </p>
        </div>

        <div v-if="!propostas.length" class="p-6">
          <EmptyState
            titulo="Nenhuma proposta registrada"
            descricao="Use o formulário acima para registrar os orçamentos das empresas desta região."
          />
        </div>

        <div v-else class="overflow-x-auto">
          <table class="w-full min-w-[900px] border-collapse text-left text-sm">
            <thead>
              <tr class="border-b border-slate-200 bg-slate-50/70 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                <th v-if="sugerida && podeConcluir" class="w-10 py-3 pl-5"><span class="sr-only">Selecionar</span></th>
                <th class="px-5 py-3 text-center">Posição</th>
                <th class="px-4 py-3 text-right">Nota</th>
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
              <tr
                v-for="p in propostas"
                :key="p.id"
                class="transition"
                :class="
                  p.id === cotacao.propostaEscolhidaId || (podeConcluir && p.id === selecionadaId)
                    ? 'bg-emerald-50/70'
                    : 'hover:bg-slate-50/80'
                "
              >
                <td v-if="sugerida && podeConcluir" class="py-3.5 pl-5">
                  <input
                    v-if="rankingPorId.has(p.id)"
                    v-model="selecionadaId"
                    type="radio"
                    name="proposta-selecionada"
                    :value="p.id"
                    :aria-label="`Selecionar a proposta de ${p.empresa.nomeFantasia}`"
                    class="h-4 w-4 border-slate-300 text-emerald-600 focus:ring-emerald-500"
                  />
                </td>
                <td class="px-5 py-3.5 text-center font-bold text-slate-700">
                  {{ rankingPorId.has(p.id) ? `${rankingPorId.get(p.id).posicao}º` : '—' }}
                </td>
                <td class="px-4 py-3.5 text-right font-semibold text-slate-700">
                  {{ rankingPorId.has(p.id) ? numero(rankingPorId.get(p.id).notaFinal) : '—' }}
                </td>
                <td class="px-5 py-3.5 font-semibold text-slate-900">
                  <div class="flex flex-wrap items-center gap-1.5">
                    {{ p.empresa.nomeFantasia }}
                    <StatusBadge v-if="p.id === cotacao.propostaEscolhidaId" tipo="CONCLUIDA" texto="Escolhida" />
                    <StatusBadge
                      v-else-if="cotacao.situacao === 'ABERTA' && rankingPorId.get(p.id)?.recomendada"
                      tipo="RECOMENDADA"
                      texto="Indicada"
                    />
                  </div>
                </td>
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

    <ModalConfirmacao
      :aberto="confirmandoConclusao && Boolean(selecionada)"
      titulo="Concluir cotação?"
      :descricao="
        selecionada
          ? `Concluir a cotação com a proposta de ${selecionada.empresa.nomeFantasia} (${selecionada.posicao}º no ranking, ${moeda(selecionada.precoTotal)})` +
            (selecionada.recomendada ? ', a proposta sugerida' : ', diferente da sugerida') +
            '? A escolha é definitiva e libera os contatos da empresa para o cliente.'
          : ''
      "
      texto-confirmar="Concluir cotação"
      :ocupado="ocupado"
      @confirmar="concluir"
      @cancelar="confirmandoConclusao = false"
    />
  </div>
</template>
