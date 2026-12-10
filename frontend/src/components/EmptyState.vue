<script setup>
defineProps({
  titulo: { type: String, required: true },
  descricao: { type: String, default: '' }
})
</script>

<template>
  <div class="flex flex-col items-center justify-center rounded-2xl border border-dashed border-slate-300 bg-slate-50/70 px-6 py-12 text-center">
    <div v-if="$slots.icone" class="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-white text-slate-400 shadow-xs ring-1 ring-slate-200">
      <slot name="icone" />
    </div>
    <h3 class="text-base font-semibold text-slate-900">{{ titulo }}</h3>
    <p v-if="descricao" class="mt-1 max-w-md text-sm text-slate-500">{{ descricao }}</p>
    <div v-if="$slots.acao" class="mt-5">
      <slot name="acao" />
    </div>
  </div>
</template>
