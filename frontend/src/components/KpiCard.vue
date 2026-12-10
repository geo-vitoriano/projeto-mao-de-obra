<script setup>
defineProps({
  rotulo: { type: String, required: true },
  valor: { type: [String, Number], required: true },
  subtitulo: { type: String, default: '' },
  destaque: { type: String, default: 'slate' } // 'slate' | 'amber' | 'teal' | 'emerald'
})

const coresIcone = {
  slate: 'bg-slate-100 text-slate-700',
  amber: 'bg-amber-100 text-amber-700',
  teal: 'bg-teal-100 text-teal-700',
  emerald: 'bg-emerald-100 text-emerald-700'
}
</script>

<template>
  <div class="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-xs transition hover:border-slate-300">
    <div class="flex items-start justify-between gap-3">
      <div class="min-w-0">
        <p class="text-xs font-medium tracking-wide text-slate-500 uppercase">{{ rotulo }}</p>
        <p class="mt-2 truncate text-2xl font-bold tracking-tight text-slate-900">{{ valor }}</p>
        <p v-if="subtitulo" class="mt-1 text-xs text-slate-500">{{ subtitulo }}</p>
      </div>
      <div
        v-if="$slots.icone"
        class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
        :class="coresIcone[destaque] || coresIcone.slate"
      >
        <slot name="icone" />
      </div>
    </div>
  </div>
</template>
