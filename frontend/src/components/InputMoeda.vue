<script setup>
import { ref, watch } from 'vue'
import { formatarValorMoeda, interpretarMoedaColada, mascaraMoeda } from '../formatos'

const props = defineProps({
  modelValue: { type: [Number, String, null], default: null },
  min: { type: Number, default: 0 },
  max: { type: Number, default: null },
  required: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
  placeholder: { type: String, default: '0,00' },
  id: { type: String, default: undefined }
})

const emit = defineEmits(['update:modelValue'])

const inputRef = ref(null)
const textoExibido = ref(formatarValorMoeda(props.modelValue))

function validarCampo(valor) {
  const el = inputRef.value
  if (!el) return
  if (valor === null || valor === undefined || valor === '') {
    el.setCustomValidity('')
    return
  }
  if (props.min !== null && valor < props.min) {
    el.setCustomValidity(`O valor deve ser de pelo menos R$ ${formatarValorMoeda(props.min)}.`)
    return
  }
  if (props.max !== null && valor > props.max) {
    el.setCustomValidity(`O valor deve ser de no máximo R$ ${formatarValorMoeda(props.max)}.`)
    return
  }
  el.setCustomValidity('')
}

watch(
  () => props.modelValue,
  (novo) => {
    const formatado = formatarValorMoeda(novo)
    if (formatado !== textoExibido.value) {
      textoExibido.value = formatado
    }
    validarCampo(novo)
  }
)

function aoDigitar(evento) {
  const { texto, valor } = mascaraMoeda(evento.target.value)
  textoExibido.value = texto
  evento.target.value = texto
  validarCampo(valor)
  emit('update:modelValue', valor)
}

function aoColar(evento) {
  const colado = evento.clipboardData?.getData('text')
  if (colado === undefined) return
  evento.preventDefault()
  const { texto, valor } = interpretarMoedaColada(colado)
  textoExibido.value = texto
  if (inputRef.value) inputRef.value.value = texto
  validarCampo(valor)
  emit('update:modelValue', valor)
}
</script>

<template>
  <div class="relative">
    <span
      class="pointer-events-none absolute top-1/2 left-3.5 -translate-y-1/2 text-sm font-medium text-slate-400 select-none"
      aria-hidden="true"
    >
      R$
    </span>
    <input
      :id="id"
      ref="inputRef"
      :value="textoExibido"
      type="text"
      inputmode="numeric"
      autocomplete="off"
      :required="required"
      :disabled="disabled"
      :placeholder="placeholder"
      class="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-3.5 pl-10 text-sm text-slate-900 outline-none focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20 disabled:bg-slate-50 disabled:text-slate-400"
      @input="aoDigitar"
      @paste="aoColar"
    />
  </div>
</template>
