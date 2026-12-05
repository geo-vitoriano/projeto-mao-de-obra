<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Chart } from 'chart.js/auto'

const props = defineProps({
  configuracao: { type: Object, required: true },
  descricao: { type: String, required: true }
})

const canvas = ref(null)
let grafico = null

function desenhar() {
  grafico?.destroy()
  grafico = new Chart(canvas.value, props.configuracao)
}

onMounted(desenhar)
watch(() => props.configuracao, desenhar)
onBeforeUnmount(() => grafico?.destroy())
</script>

<template>
  <div class="grafico">
    <canvas ref="canvas" role="img" :aria-label="descricao"></canvas>
  </div>
</template>
