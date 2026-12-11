<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, Send, Sliders, AlertCircle, Info, CheckCircle2 } from 'lucide-vue-next'
import { api } from '../../api'
import { mascaraDecimal, rotulos } from '../../formatos'
import { mostrarToast } from '../../toast'

const props = defineProps({ modoAdmin: { type: Boolean, default: false } })
const router = useRouter()
const regioes = ref([])
const erro = ref('')
const enviando = ref(false)

const form = ref({
  tipoServico: 'REFORMA',
  tipoImovel: 'CASA',
  regiaoId: '',
  areaM2: null,
  descricao: '',
  prazoPropostasDias: 7,
  marcas: '',
  prazoMaximoObraDias: '',
  formaPagamento: '',
  pesos: { preco: 50, prazo: 25, pagamento: 15, marca: 10 }
})

const areaM2Texto = ref('')

function aoDigitarArea(evento) {
  const { texto, valor } = mascaraDecimal(evento.target.value, 5, 2)
  areaM2Texto.value = texto
  evento.target.value = texto
  form.value.areaM2 = valor

  if (valor === null) {
    evento.target.setCustomValidity('')
  } else if (valor < 1) {
    evento.target.setCustomValidity('A área deve ser de pelo menos 1 m².')
  } else if (valor > 10000) {
    evento.target.setCustomValidity('A área deve ser de no máximo 10.000 m².')
  } else {
    evento.target.setCustomValidity('')
  }
}

const somaPesos = computed(() => Object.values(form.value.pesos).reduce((s, v) => s + Number(v || 0), 0))

const criterios = [
  { chave: 'preco', rotulo: 'Preço (material + mão de obra)', cor: 'text-teal-700' },
  { chave: 'prazo', rotulo: 'Prazo de conclusão', cor: 'text-amber-700' },
  { chave: 'pagamento', rotulo: 'Forma de pagamento', cor: 'text-emerald-700' },
  { chave: 'marca', rotulo: 'Marca dos materiais', cor: 'text-slate-700' }
]

const presetsPesos = [
  { rotulo: 'Menor preço', pesos: { preco: 70, prazo: 15, pagamento: 10, marca: 5 } },
  { rotulo: 'Equilibrado', pesos: { preco: 45, prazo: 25, pagamento: 20, marca: 10 } },
  { rotulo: 'Entrega mais rápida', pesos: { preco: 20, prazo: 60, pagamento: 10, marca: 10 } }
]

function aplicarPreset(preset) {
  form.value.pesos = { ...preset.pesos }
}

function presetAtivo(preset) {
  return Object.entries(preset.pesos).every(([k, v]) => Number(form.value.pesos[k]) === v)
}

onMounted(async () => {
  try {
    regioes.value = await api.get('/regioes')
  } catch (e) {
    erro.value = e.message
  }
})

async function criar() {
  erro.value = ''
  enviando.value = true
  const f = form.value
  const marcas = f.marcas.split(',').map((m) => m.trim()).filter(Boolean)
  try {
    const endpoint = props.modoAdmin ? '/admin/cotacoes' : '/cotacoes'
    const destinoBase = props.modoAdmin ? '/admin/cotacoes' : '/cotacoes'
    const cotacao = await api.post(endpoint, {
      tipoServico: f.tipoServico,
      tipoImovel: f.tipoImovel,
      regiaoId: Number(f.regiaoId),
      areaM2: Number(f.areaM2),
      descricao: f.descricao,
      prazoPropostasDias: Number(f.prazoPropostasDias),
      preferencias: {
        marcas,
        prazoMaximoObraDias: f.prazoMaximoObraDias ? Number(f.prazoMaximoObraDias) : null,
        formaPagamento: f.formaPagamento || null
      },
      pesos: Object.fromEntries(Object.entries(f.pesos).map(([k, v]) => [k, Number(v)]))
    })
    mostrarToast(`Cotação #${cotacao.id} criada com sucesso!`, 'sucesso')
    router.push(`${destinoBase}/${cotacao.id}`)
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="mx-auto max-w-4xl space-y-6">
    <!-- Cabeçalho -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <RouterLink
          :to="modoAdmin ? '/admin/cotacoes' : '/cotacoes'"
          class="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-800"
        >
          <ArrowLeft class="h-3.5 w-3.5" />
          {{ modoAdmin ? 'Voltar para cotações recebidas' : 'Voltar para minhas cotações' }}
        </RouterLink>
        <h1 class="mt-1.5 text-2xl font-bold tracking-tight text-slate-900">Nova cotação</h1>
        <p class="mt-1 text-sm text-slate-500">As empresas ativas da região selecionada recebem o pedido e enviam propostas até o prazo.</p>
      </div>
    </div>

    <div v-if="!regioes.length && !erro" class="flex items-start gap-3 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-3.5 text-sm text-amber-900">
      <Info class="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
      <span>Nenhuma região disponível ainda. Peça ao administrador para cadastrar regiões e empresas ativas.</span>
    </div>

    <form class="space-y-6" @submit.prevent="criar">
      <!-- Etapa 1: A obra -->
      <section class="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div class="mb-5 flex items-center gap-2.5">
          <span class="flex h-7 w-7 items-center justify-center rounded-lg bg-slate-900 text-xs font-bold text-amber-400">1</span>
          <h2 class="text-base font-bold text-slate-900">Dados da obra</h2>
        </div>

        <div class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Tipo de serviço</label>
            <select
              v-model="form.tipoServico"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            >
              <option v-for="(r, v) in rotulos.tipoServico" :key="v" :value="v">{{ r }}</option>
            </select>
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Tipo de imóvel</label>
            <select
              v-model="form.tipoImovel"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            >
              <option v-for="(r, v) in rotulos.tipoImovel" :key="v" :value="v">{{ r }}</option>
            </select>
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Região</label>
            <select
              v-model="form.regiaoId"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            >
              <option value="" disabled>Selecione a cidade</option>
              <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
            </select>
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Área aproximada (m²)</label>
            <input
              :value="areaM2Texto"
              type="text"
              inputmode="decimal"
              autocomplete="off"
              required
              placeholder="Ex.: 85 ou 1.250,50"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
              @input="aoDigitarArea"
            />
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Receber propostas por (dias)</label>
            <input
              v-model="form.prazoPropostasDias"
              type="number"
              min="3"
              max="30"
              required
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>
        </div>

        <div class="mt-4">
          <label class="mb-1.5 block text-sm font-medium text-slate-700">Descrição detalhada do serviço</label>
          <textarea
            v-model="form.descricao"
            rows="4"
            minlength="20"
            maxlength="2000"
            required
            placeholder="Ex.: reforma completa da cozinha e de dois banheiros, com troca de piso porcelanato, bancadas e louças."
            class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
          <p class="mt-1 text-xs text-slate-400">Mínimo de 20 caracteres ({{ form.descricao.length }}/2000).</p>
        </div>
      </section>

      <!-- Etapa 2: Preferências -->
      <section class="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div class="mb-5 flex items-center gap-2.5">
          <span class="flex h-7 w-7 items-center justify-center rounded-lg bg-slate-900 text-xs font-bold text-amber-400">2</span>
          <div>
            <h2 class="text-base font-bold text-slate-900">Preferências (opcional)</h2>
            <p class="text-xs text-slate-500">Usadas para pontuar melhor as empresas mais alinhadas ao que você busca.</p>
          </div>
        </div>

        <div class="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Marcas preferidas</label>
            <input
              v-model="form.marcas"
              placeholder="Ex.: Tigre, Deca, Portobello"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
            <p class="mt-1 text-xs text-slate-400">Separe várias marcas por vírgula.</p>
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Prazo máximo da obra (dias)</label>
            <input
              v-model="form.prazoMaximoObraDias"
              type="number"
              min="1"
              placeholder="Ex.: 60"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            />
          </div>

          <div>
            <label class="mb-1.5 block text-sm font-medium text-slate-700">Forma de pagamento preferida</label>
            <select
              v-model="form.formaPagamento"
              class="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
            >
              <option value="">Sem preferência</option>
              <option v-for="(r, v) in rotulos.tipoPagamento" :key="v" :value="v">{{ r }}</option>
            </select>
          </div>
        </div>
      </section>

      <!-- Etapa 3: Pesos da indicação -->
      <section class="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div class="mb-5 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div class="flex items-center gap-2.5">
            <span class="flex h-7 w-7 items-center justify-center rounded-lg bg-slate-900 text-xs font-bold text-amber-400">3</span>
            <div>
              <h2 class="flex items-center gap-1.5 text-base font-bold text-slate-900">
                <Sliders class="h-4 w-4 text-amber-600" />
                Peso de cada critério na indicação
              </h2>
              <p class="text-xs text-slate-500">Defina quanto cada fator influencia o ranking automático (soma deve ser 100%).</p>
            </div>
          </div>
          <span
            class="inline-flex items-center gap-1.5 self-start rounded-full px-3 py-1 text-xs font-bold ring-1 ring-inset sm:self-auto"
            :class="somaPesos === 100 ? 'bg-emerald-50 text-emerald-700 ring-emerald-600/20' : 'bg-rose-50 text-rose-700 ring-rose-600/20'"
          >
            <CheckCircle2 v-if="somaPesos === 100" class="h-3.5 w-3.5" />
            <AlertCircle v-else class="h-3.5 w-3.5" />
            Total: {{ somaPesos }}%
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

        <div class="grid grid-cols-1 gap-5 sm:grid-cols-2">
          <div v-for="c in criterios" :key="c.chave" class="rounded-xl border border-slate-100 bg-slate-50/80 p-4">
            <div class="mb-2 flex items-center justify-between text-sm">
              <span class="font-medium text-slate-700">{{ c.rotulo }}</span>
              <span class="font-bold" :class="c.cor">{{ form.pesos[c.chave] }}%</span>
            </div>
            <input
              v-model.number="form.pesos[c.chave]"
              type="range"
              min="0"
              max="100"
              step="5"
              class="slider-amber w-full"
            />
          </div>
        </div>
      </section>

      <div v-if="erro" class="flex items-start gap-2.5 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
        <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
        <span>{{ erro }}</span>
      </div>

      <div class="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
        <RouterLink
          to="/cotacoes"
          class="inline-flex items-center justify-center rounded-xl border border-slate-300 bg-white px-5 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
        >
          Cancelar
        </RouterLink>
        <button
          type="submit"
          :disabled="enviando || somaPesos !== 100"
          class="inline-flex items-center justify-center gap-2 rounded-xl bg-amber-500 px-6 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-50"
        >
          <Send class="h-4 w-4" />
          {{ enviando ? 'Enviando…' : 'Solicitar cotação' }}
        </button>
      </div>
    </form>
  </div>
</template>
