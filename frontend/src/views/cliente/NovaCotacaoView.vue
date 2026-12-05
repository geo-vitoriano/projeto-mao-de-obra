<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../../api'
import { rotulos } from '../../formatos'

const router = useRouter()
const regioes = ref([])
const erro = ref('')
const enviando = ref(false)

const form = ref({
  tipoServico: 'REFORMA',
  tipoImovel: 'CASA',
  regiaoId: '',
  areaM2: '',
  descricao: '',
  prazoPropostasDias: 7,
  marcas: '',
  prazoMaximoObraDias: '',
  formaPagamento: '',
  pesos: { preco: 50, prazo: 25, pagamento: 15, marca: 10 }
})

const somaPesos = computed(() => Object.values(form.value.pesos).reduce((s, v) => s + Number(v || 0), 0))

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
    const cotacao = await api.post('/cotacoes', {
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
    router.push(`/cotacoes/${cotacao.id}`)
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="cabecalho">
    <div>
      <h1>Nova cotação</h1>
      <p class="secundario">As empresas ativas da região recebem o pedido e enviam propostas até o prazo.</p>
    </div>
  </div>

  <div v-if="!regioes.length && !erro" class="aviso">
    Nenhuma região disponível ainda. Peça ao administrador para cadastrar regiões e empresas.
  </div>

  <form @submit.prevent="criar">
    <div class="cartao">
      <h2>A obra</h2>
      <div class="campos">
        <label>Serviço
          <select v-model="form.tipoServico">
            <option v-for="(r, v) in rotulos.tipoServico" :key="v" :value="v">{{ r }}</option>
          </select>
        </label>
        <label>Imóvel
          <select v-model="form.tipoImovel">
            <option v-for="(r, v) in rotulos.tipoImovel" :key="v" :value="v">{{ r }}</option>
          </select>
        </label>
        <label>Região
          <select v-model="form.regiaoId" required>
            <option value="" disabled>Selecione</option>
            <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
          </select>
        </label>
        <label>Área aproximada (m²)
          <input v-model="form.areaM2" type="number" min="1" max="10000" step="0.01" required />
        </label>
        <label>Receber propostas por (dias)
          <input v-model="form.prazoPropostasDias" type="number" min="3" max="30" required />
        </label>
      </div>
      <label style="margin-top: 12px">Descrição do serviço
        <textarea v-model="form.descricao" minlength="20" maxlength="2000" required
                  placeholder="Ex.: reforma completa da cozinha e de dois banheiros, com troca de piso e louças."></textarea>
      </label>
    </div>

    <div class="cartao">
      <h2>Preferências (opcional)</h2>
      <div class="campos">
        <label>Marcas preferidas
          <input v-model="form.marcas" placeholder="Ex.: Tigre, Deca" />
          <span class="secundario pequeno">Separe por vírgula.</span>
        </label>
        <label>Prazo máximo da obra (dias)
          <input v-model="form.prazoMaximoObraDias" type="number" min="1" />
        </label>
        <label>Forma de pagamento preferida
          <select v-model="form.formaPagamento">
            <option value="">Sem preferência</option>
            <option v-for="(r, v) in rotulos.tipoPagamento" :key="v" :value="v">{{ r }}</option>
          </select>
        </label>
      </div>
    </div>

    <div class="cartao">
      <h2>Peso de cada critério na indicação</h2>
      <p class="secundario pequeno">Quanto maior o peso, mais o critério influencia o ranking. A soma deve ser 100.</p>
      <div class="campos">
        <label>Preço <input v-model="form.pesos.preco" type="number" min="0" max="100" /></label>
        <label>Prazo <input v-model="form.pesos.prazo" type="number" min="0" max="100" /></label>
        <label>Pagamento <input v-model="form.pesos.pagamento" type="number" min="0" max="100" /></label>
        <label>Marca <input v-model="form.pesos.marca" type="number" min="0" max="100" /></label>
      </div>
      <p :class="somaPesos === 100 ? 'secundario pequeno' : 'erro'">Soma atual: {{ somaPesos }}</p>
    </div>

    <div v-if="erro" class="erro">{{ erro }}</div>
    <div class="acoes">
      <button :disabled="enviando || somaPesos !== 100">{{ enviando ? 'Enviando…' : 'Solicitar cotação' }}</button>
      <RouterLink to="/cotacoes" class="botao secundario">Cancelar</RouterLink>
    </div>
  </form>
</template>
