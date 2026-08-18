<script setup>
defineProps({
  title: { type: String, required: true },
  description: { type: String, required: true },
})
</script>

<template>
  <div class="placeholder">
    <h3>{{ title }}</h3>
    <p>{{ description }}</p>
  </div>
</template>

<style scoped>
.placeholder {
  padding: 1.5rem 1rem;
  color: #6b7280;
}

.placeholder h3 {
  margin: 0 0 0.5rem;
  color: #374151;
  font-size: 1rem;
}

.placeholder p {
  margin: 0;
  font-size: 0.9rem;
  line-height: 1.5;
}
</style>
