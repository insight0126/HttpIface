<script setup>
import { computed } from 'vue'

const props = defineProps({
  active: { type: String, required: true },
  isAdmin: { type: Boolean, default: false },
})

const emit = defineEmits(['change'])

const items = computed(() => {
  const base = [
    { id: 'collections', label: 'Collections', icon: '📁' },
    { id: 'environments', label: 'Environments', icon: '🧩' },
    { id: 'history', label: 'History', icon: '🕐' },
    { id: 'flows', label: 'Flows', icon: '🔀' },
  ]
  if (props.isAdmin) {
    base.push({ id: 'users', label: 'Users', icon: '👤' })
  }
  return base
})
</script>

<template>
  <nav class="nav-rail" aria-label="主导航">
    <button
      v-for="item in items"
      :key="item.id"
      type="button"
      class="rail-item"
      :class="{ active: active === item.id }"
      :title="item.label"
      @click="emit('change', item.id)"
    >
      <span class="icon" aria-hidden="true">{{ item.icon }}</span>
      <span class="label">{{ item.label }}</span>
    </button>
  </nav>
</template>

<style scoped>
.nav-rail {
  width: 72px;
  flex-shrink: 0;
  background: #ededed;
  border-right: 1px solid #e0e0e0;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  padding: 0.5rem 0;
  gap: 0.15rem;
}

.rail-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.2rem;
  padding: 0.65rem 0.25rem;
  border: none;
  background: transparent;
  cursor: pointer;
  color: #555;
  font-size: 0.65rem;
  line-height: 1.1;
}

.rail-item:hover {
  background: #e2e2e2;
}

.rail-item.active {
  background: #fff;
  color: #ff6c37;
  box-shadow: inset 3px 0 0 #ff6c37;
}

.icon {
  font-size: 1.15rem;
}

.label {
  max-width: 68px;
  text-align: center;
  word-break: break-word;
}
</style>
