<script setup>
import { nextTick, onMounted, onUnmounted, ref } from 'vue'

defineProps({
  busy: { type: Boolean, default: false },
})

const emit = defineEmits(['import-file', 'export'])

const open = ref(false)
const root = ref(null)
const fileInput = ref(null)

const toggle = () => {
  open.value = !open.value
}

const close = () => {
  open.value = false
}

const onExportClick = (event) => {
  event.preventDefault()
  event.stopPropagation()
  close()
  // nextTick 确保菜单关闭后再触发，避免与 document pointerdown 打架
  nextTick(() => emit('export'))
}

const onImportClick = (event) => {
  event.preventDefault()
  event.stopPropagation()
  close()
  nextTick(() => fileInput.value?.click())
}

const onFileChange = (event) => {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  emit('import-file', file)
}

const onDocPointer = (event) => {
  if (!open.value) return
  if (root.value && root.value.contains(event.target)) return
  close()
}

const onKeydown = (event) => {
  if (event.key === 'Escape') close()
}

onMounted(() => {
  document.addEventListener('pointerdown', onDocPointer, true)
  document.addEventListener('keydown', onKeydown)
})

onUnmounted(() => {
  document.removeEventListener('pointerdown', onDocPointer, true)
  document.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <div ref="root" class="file-menu">
    <button type="button" class="ghost" :disabled="busy" @click="toggle">File</button>
    <ul v-if="open" class="menu" role="menu">
      <li role="menuitem">
        <button type="button" :disabled="busy" @click="onImportClick">导入…</button>
      </li>
      <li role="menuitem">
        <button type="button" :disabled="busy" @click="onExportClick">导出当前集合</button>
      </li>
    </ul>
    <input
      ref="fileInput"
      class="hidden-file"
      type="file"
      accept=".json,.http,.txt,application/json,text/plain"
      @change="onFileChange"
    />
  </div>
</template>

<style scoped>
.file-menu {
  position: relative;
}

.ghost {
  padding: 0.3rem 0.7rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.ghost:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.menu {
  position: absolute;
  top: calc(100% + 4px);
  left: 0;
  z-index: 2000;
  min-width: 160px;
  margin: 0;
  padding: 0.3rem 0;
  list-style: none;
  background: #fff;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.menu button {
  display: block;
  width: 100%;
  border: none;
  background: transparent;
  text-align: left;
  padding: 0.45rem 0.9rem;
  font: inherit;
  font-size: 0.85rem;
  color: #333;
  cursor: pointer;
}

.menu button:hover:not(:disabled) {
  background: #fff3ee;
  color: #c45c1a;
}

.menu button:disabled {
  color: #bbb;
  cursor: not-allowed;
}

.hidden-file {
  display: none;
}
</style>
