<script setup>
import { logado } from './sessao'
import AppLayout from './components/AppLayout.vue'
import ToastContainer from './components/ToastContainer.vue'
</script>

<template>
  <AppLayout v-if="logado()">
    <RouterView />
  </AppLayout>
  <RouterView v-else />
  <ToastContainer />
</template>
