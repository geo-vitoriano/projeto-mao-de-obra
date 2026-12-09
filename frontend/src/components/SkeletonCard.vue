<script setup>
defineProps({
  linhas: { type: Number, default: 3 }
})
</script>

<template>
  <div class="animate-pulse rounded-2xl border border-slate-200 bg-white p-6">
    <div class="h-5 w-44 rounded-lg bg-slate-200" />
    <div class="mt-4 space-y-3">
      <div v-for="i in linhas" :key="i" class="h-4 rounded-lg bg-slate-100" :class="i === linhas ? 'w-2/3' : 'w-full'" />
    </div>
  </div>
</template>
