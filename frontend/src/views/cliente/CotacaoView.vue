<script setup>
import { computed, onMounted, ref } from 'vue'
import { api, query } from '../../api'
import { moeda, numero, data, dataHora, rotulos, pagamento } from '../../formatos'
import { configPrecos, configDispersao, configNotas } from '../../graficos'
import Grafico from '../../components/Grafico.vue'

const props = defineProps({ id: { type: String, required: true } })

const cotacao = ref(null)
const propostas = ref([])
const dashboard = ref(null)
const escolhida = ref(null)
const ordenarPor = ref('RANKING')
const pesos = ref(null)
const erro = ref('')
const mensagem = ref('')
const ocupado = ref(false)

const aberta = computed(() => cotacao.value?.situacao === 'ABERTA')
const somaPesos = computed(() => (pesos.value ? Object.values(pesos.value).reduce((s, v) => s + Number(v || 0), 0) : 0))

// Configurações dos gráficos só mudam quando o dashboard é recarregado
const itensDashboard = computed(() => (dashboard.value?.disponivel ? dashboard.value.propostas : []))
const graficoPrecos = computed(() => configPrecos(itensDashboard.value))
const graficoDispersao = computed(() => configDispersao(itensDashboard.value))
const graficoNotas = computed(() => configNotas(itensDashboard.value))

async function carregarPropostas() {
  propostas.value = await api.get(`/cotacoes/${props.id}/propostas` + query({ ordenarPor: ordenarPor.value }))
}

async function carregar() {
  erro.value = ''
  try {
    cotacao.value = await api.get(`/cotacoes/${props.id}`)
    pesos.value = { ...cotacao.value.pesos }
    await carregarPropostas()
    dashboard.value = await api.get(`/cotacoes/${props.id}/dashboard`)
    escolhida.value = cotacao.value.propostaEscolhidaId
      ? await api.get(`/cotacoes/${props.id}/propostas/${cotacao.value.propostaEscolhidaId}`)
      : null
  } catch (e) {
    erro.value = e.message
  }
}

async function executar(acao, sucesso) {
  erro.value = ''
  mensagem.value = ''
  ocupado.value = true
  try {
    await acao()
    mensagem.value = sucesso
    await carregar()
  } catch (e) {
    erro.value = e.message
  } finally {
    ocupado.value = false
  }
}

function escolher(p) {
  if (!confirm(`Escolher a proposta de ${p.empresa.nomeFantasia} (${moeda(p.precoTotal)})? A cotação será concluída.`)) return
  executar(() => api.post(`/cotacoes/${props.id}/escolha`, { propostaId: p.propostaId }),
    'Proposta escolhida! Os contatos da empresa estão abaixo.')
}

function salvarPesos() {
  const corpo = Object.fromEntries(Object.entries(pesos.value).map(([k, v]) => [k, Number(v)]))
  executar(() => api.patch(`/cotacoes/${props.id}/pesos`, corpo), 'Pesos atualizados e ranking recalculado.')
}

function cancelar() {
  if (!confirm('Cancelar esta cotação? As empresas que enviaram proposta serão avisadas.')) return
  executar(() => api.post(`/cotacoes/${props.id}/cancelamento`), 'Cotação cancelada.')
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
          {{ numero(cotacao.areaM2) }} m² · {{ cotacao.regiao.cidade }}/{{ cotacao.regiao.uf }}
        </p>
        <p class="secundario pequeno">
          Propostas até {{ dataHora(cotacao.prazoPropostasAte) }}
          <span v-if="cotacao.prazoPropostasEncerrado"> (prazo encerrado)</span>
        </p>
      </div>
      <RouterLink to="/cotacoes" class="botao secundario">Voltar</RouterLink>
    </div>

    <div v-if="mensagem" class="sucesso">{{ mensagem }}</div>
    <div v-if="erro" class="erro">{{ erro }}</div>

    <div v-if="escolhida" class="cartao">
      <h2>Empresa escolhida</h2>
      <p>
        <strong>{{ escolhida.empresa.nomeFantasia }}</strong> — {{ moeda(escolhida.precoTotal) }} em
        {{ escolhida.prazoConclusaoDias }} dias ({{ cotacao.posicaoRankingEscolhida }}º no ranking).
      </p>
      <p v-if="escolhida.contato">
        Contato: <a :href="`mailto:${escolhida.contato.email}`">{{ escolhida.contato.email }}</a> ·
        {{ escolhida.contato.telefone }}
      </p>
    </div>

    <div class="cartao">
      <h2>Descrição</h2>
      <p style="margin: 0; white-space: pre-line">{{ cotacao.descricao }}</p>
    </div>

    <h2>Comparativo</h2>
    <div v-if="dashboard && !dashboard.disponivel" class="aviso">
      {{ dashboard.mensagem }}. Propostas recebidas até agora: {{ dashboard.quantidadePropostas }}.
    </div>
    <template v-if="dashboard?.disponivel">
      <div class="indicadores">
        <div class="indicador"><div class="rotulo">Menor preço</div><div class="valor">{{ moeda(dashboard.indicadores.menorPreco) }}</div></div>
        <div class="indicador"><div class="rotulo">Preço médio</div><div class="valor">{{ moeda(dashboard.indicadores.precoMedio) }}</div></div>
        <div class="indicador"><div class="rotulo">Maior preço</div><div class="valor">{{ moeda(dashboard.indicadores.maiorPreco) }}</div></div>
        <div class="indicador">
          <div class="rotulo">Economia potencial</div>
          <div class="valor">{{ moeda(dashboard.indicadores.economiaPotencial) }}</div>
          <div class="rotulo">{{ numero(dashboard.indicadores.economiaPercentual) }}% abaixo da média</div>
        </div>
        <div class="indicador">
          <div class="rotulo">Prazos</div>
          <div class="valor">{{ dashboard.indicadores.menorPrazoDias }}–{{ dashboard.indicadores.maiorPrazoDias }} dias</div>
        </div>
      </div>
      <div class="grade">
        <div class="cartao">
          <h3>Preço de cada proposta</h3>
          <Grafico :configuracao="graficoPrecos" descricao="Preço total de cada proposta, dividido em material e mão de obra" />
        </div>
        <div class="cartao">
          <h3>Preço × prazo</h3>
          <Grafico :configuracao="graficoDispersao" descricao="Preço total e prazo de cada proposta" />
        </div>
        <div class="cartao">
          <h3>Nota da indicação</h3>
          <Grafico :configuracao="graficoNotas" descricao="Nota final de cada proposta" />
        </div>
      </div>
    </template>

    <div class="cartao">
      <div class="cabecalho" style="margin-bottom: 8px">
        <h2 style="margin: 0">Propostas ({{ propostas.length }})</h2>
        <label class="linha">Ordenar por
          <select v-model="ordenarPor" @change="carregarPropostas">
            <option value="RANKING">Ranking</option>
            <option value="PRECO">Menor preço</option>
            <option value="PRAZO">Menor prazo</option>
          </select>
        </label>
      </div>
      <p v-if="!propostas.length" class="vazio">Nenhuma proposta válida ainda.</p>
      <div v-else class="tabela-rolagem">
        <table>
          <thead>
            <tr>
              <th>Posição</th><th>Empresa</th><th class="num">Nota</th><th class="num">Preço total</th>
              <th class="num">Material</th><th class="num">Mão de obra</th><th class="num">Prazo</th>
              <th>Pagamento</th><th>Marcas</th><th>Validade</th><th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in propostas" :key="p.propostaId" :class="{ destaque: p.propostaId === cotacao.propostaEscolhidaId }">
              <td>{{ p.posicao }}º <span v-if="p.recomendada" class="selo recomendada">Recomendada</span></td>
              <td>{{ p.empresa.nomeFantasia }}</td>
              <td class="num"><strong>{{ numero(p.notaFinal) }}</strong></td>
              <td class="num">{{ moeda(p.precoTotal) }}</td>
              <td class="num">{{ moeda(p.precoMaterial) }}</td>
              <td class="num">{{ moeda(p.precoMaoDeObra) }}</td>
              <td class="num">{{ p.prazoConclusaoDias }} dias</td>
              <td>{{ pagamento(p.pagamento) }}</td>
              <td>{{ p.marcas.join(', ') }}</td>
              <td>{{ data(p.validadeAte) }}</td>
              <td>
                <button v-if="aberta" class="pequeno" :disabled="ocupado" @click="escolher(p)">Escolher</button>
                <span v-else-if="p.propostaId === cotacao.propostaEscolhidaId" class="selo CONCLUIDA">Escolhida</span>
              </td>
            </tr>
          </tbody>
        </table>
        <p class="secundario pequeno">
          Notas por critério da 1ª colocada: preço {{ propostas[0]?.notas.preco }}, prazo {{ propostas[0]?.notas.prazo }},
          pagamento {{ propostas[0]?.notas.pagamento }}, marca {{ propostas[0]?.notas.marca }} (de 0 a 1).
        </p>
      </div>
    </div>

    <div v-if="aberta && pesos" class="cartao">
      <h2>Peso de cada critério</h2>
      <form @submit.prevent="salvarPesos">
        <div class="campos">
          <label>Preço <input v-model="pesos.preco" type="number" min="0" max="100" /></label>
          <label>Prazo <input v-model="pesos.prazo" type="number" min="0" max="100" /></label>
          <label>Pagamento <input v-model="pesos.pagamento" type="number" min="0" max="100" /></label>
          <label>Marca <input v-model="pesos.marca" type="number" min="0" max="100" /></label>
        </div>
        <div class="acoes">
          <button :disabled="ocupado || somaPesos !== 100">Recalcular ranking</button>
          <span :class="somaPesos === 100 ? 'secundario pequeno' : 'erro'">Soma: {{ somaPesos }}</span>
        </div>
      </form>
    </div>

    <div v-if="aberta" class="acoes">
      <button class="perigo" :disabled="ocupado" @click="cancelar">Cancelar cotação</button>
    </div>
  </template>
</template>
