<script setup>
import { computed, onMounted, ref } from 'vue'
import { api, query } from '../../api'
import { moeda, numero, data, dataHora, rotulos, pagamento, diasAFrente } from '../../formatos'

const props = defineProps({ id: { type: String, required: true } })

const cotacao = ref(null)
const propostas = ref([])
const empresas = ref([])
const erro = ref('')
const mensagem = ref('')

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
  if (p.marcas?.length) partes.push(`marcas ${p.marcas.join(', ')}`)
  if (p.prazoMaximoObraDias) partes.push(`até ${p.prazoMaximoObraDias} dias`)
  if (p.formaPagamento) partes.push(rotulos.tipoPagamento[p.formaPagamento].toLowerCase())
  return partes.join(' · ')
})

async function carregar() {
  try {
    cotacao.value = await api.get(`/admin/cotacoes/${props.id}`)
    propostas.value = await api.get(`/admin/cotacoes/${props.id}/propostas`)
    empresas.value = (await api.get('/admin/empresas' + query({ regiaoId: cotacao.value.regiao.id, ativa: true, size: 100 }))).conteudo
  } catch (e) {
    erro.value = e.message
  }
}

function pagamentoDoFormulario(f) {
  if (f.tipo === 'A_VISTA') return { tipo: 'A_VISTA', percentualEntrada: 100, numeroParcelas: 1, comJuros: false }
  if (f.tipo === 'PARCELADO') return { tipo: 'PARCELADO', percentualEntrada: 0, numeroParcelas: Number(f.numeroParcelas), comJuros: f.comJuros }
  return { tipo: f.tipo, percentualEntrada: Number(f.percentualEntrada), numeroParcelas: Number(f.numeroParcelas), comJuros: f.comJuros }
}

async function registrar() {
  erro.value = ''
  mensagem.value = ''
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
    mensagem.value = `Proposta de ${p.empresa.nomeFantasia} registrada: ${moeda(p.precoTotal)}.`
    form.value = vazio()
    await carregar()
  } catch (e) {
    erro.value = e.message
  }
}

async function retirar(p) {
  if (!confirm(`Retirar a proposta de ${p.empresa.nomeFantasia}? Ela sai do ranking e fica no histórico.`)) return
  erro.value = ''
  mensagem.value = ''
  try {
    await api.delete(`/admin/propostas/${p.id}`)
    mensagem.value = 'Proposta retirada.'
    await carregar()
  } catch (e) {
    erro.value = e.message
  }
}

onMounted(carregar)
</script>

<template>
  <div v-if="erro && !cotacao" class="erro">{{ erro }}</div>
  <template v-if="cotacao">
    <div class="cabecalho">
      <div>
        <h1>Cotação #{{ cotacao.id }} <span class="selo" :class="cotacao.situacao">{{ rotulos.situacaoCotacao[cotacao.situacao] }}</span></h1>
        <p class="secundario">
          {{ rotulos.tipoServico[cotacao.tipoServico] }} · {{ rotulos.tipoImovel[cotacao.tipoImovel] }} ·
          {{ numero(cotacao.areaM2) }} m² · {{ cotacao.regiao.cidade }}/{{ cotacao.regiao.uf }} ·
          propostas até {{ dataHora(cotacao.prazoPropostasAte) }}
        </p>
        <p v-if="comPreferencias" class="secundario pequeno">Preferências do cliente: {{ comPreferencias }}</p>
      </div>
      <RouterLink to="/admin/cotacoes" class="botao secundario">Voltar</RouterLink>
    </div>

    <div class="cartao">
      <h2>Descrição</h2>
      <p style="margin: 0; white-space: pre-line">{{ cotacao.descricao }}</p>
    </div>

    <div v-if="mensagem" class="sucesso">{{ mensagem }}</div>
    <div v-if="erro" class="erro">{{ erro }}</div>

    <div v-if="podeRegistrar" class="cartao">
      <h2>Registrar proposta</h2>
      <p class="secundario pequeno">Uma nova proposta da mesma empresa substitui a anterior.</p>
      <form @submit.prevent="registrar">
        <div class="campos">
          <label>Empresa
            <select v-model="form.empresaId" required>
              <option value="" disabled>Selecione</option>
              <option v-for="e in empresas" :key="e.id" :value="e.id">{{ e.nomeFantasia }}</option>
            </select>
          </label>
          <label>Preço do material (R$) <input v-model="form.precoMaterial" type="number" min="0" step="0.01" required /></label>
          <label>Preço da mão de obra (R$) <input v-model="form.precoMaoDeObra" type="number" min="0.01" step="0.01" required /></label>
          <label>Prazo de conclusão (dias) <input v-model="form.prazoConclusaoDias" type="number" min="1" max="1095" required /></label>
          <label>Pagamento
            <select v-model="form.tipo">
              <option v-for="(r, v) in rotulos.tipoPagamento" :key="v" :value="v">{{ r }}</option>
            </select>
          </label>
          <label v-if="form.tipo === 'ENTRADA_MAIS_PARCELAS'">Entrada (%) <input v-model="form.percentualEntrada" type="number" min="1" max="99" /></label>
          <label v-if="form.tipo !== 'A_VISTA'">Parcelas <input v-model="form.numeroParcelas" type="number" :min="form.tipo === 'PARCELADO' ? 2 : 1" max="60" /></label>
          <label v-if="form.tipo !== 'A_VISTA'" class="linha" style="align-self: end"><input v-model="form.comJuros" type="checkbox" /> Com juros</label>
          <label>Marcas dos materiais <input v-model="form.marcas" placeholder="Ex.: Tigre, Portobello" required /></label>
          <label>Válida até <input v-model="form.validadeAte" type="date" required /></label>
        </div>
        <label style="margin-top: 12px">Observações <textarea v-model="form.observacoes" maxlength="1000"></textarea></label>
        <div class="acoes"><button>Registrar proposta</button></div>
      </form>
    </div>
    <div v-else class="aviso">
      Esta cotação não aceita novas propostas ({{ cotacao.situacao === 'ABERTA' ? 'prazo encerrado' : rotulos.situacaoCotacao[cotacao.situacao].toLowerCase() }}).
    </div>

    <div class="cartao">
      <h2>Propostas ({{ propostas.length }})</h2>
      <p v-if="!propostas.length" class="vazio">Nenhuma proposta registrada.</p>
      <div v-else class="tabela-rolagem">
        <table>
          <thead>
            <tr><th>Empresa</th><th class="num">Preço total</th><th class="num">Prazo</th><th>Pagamento</th><th>Marcas</th><th>Validade</th><th>Situação</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="p in propostas" :key="p.id">
              <td>{{ p.empresa.nomeFantasia }}</td>
              <td class="num">{{ moeda(p.precoTotal) }}</td>
              <td class="num">{{ p.prazoConclusaoDias }} dias</td>
              <td>{{ pagamento(p.pagamento) }}</td>
              <td>{{ p.marcas.join(', ') }}</td>
              <td>{{ data(p.validadeAte) }} <span v-if="p.vencida" class="selo CANCELADA">Vencida</span></td>
              <td><span class="selo" :class="p.situacao">{{ rotulos.situacaoProposta[p.situacao] }}</span></td>
              <td><button v-if="p.situacao === 'ATIVA' && cotacao.situacao === 'ABERTA'" class="perigo pequeno" @click="retirar(p)">Retirar</button></td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </template>
</template>
