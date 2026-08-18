<script setup>
import { ref } from 'vue'

const props = defineProps({
  rows: { type: Array, required: true },
  showType: { type: Boolean, default: false },
})

const emit = defineEmits(['update:rows'])
const fileError = ref('')

const patch = (index, field, value) => {
  const next = props.rows.map((row, i) =>
    i === index ? { ...row, [field]: value } : row,
  )
  emit('update:rows', next)
}

const addRow = () => {
  emit('update:rows', [
    ...props.rows,
    { key: '', value: '', enabled: true, type: 'text', fileName: null, fileBase64: null },
  ])
}

const removeRow = (index) => {
  emit(
    'update:rows',
    props.rows.filter((_, i) => i !== index),
  )
}

const onFile = async (index, event) => {
  const file = event.target.files?.[0]
  if (!file) return
  const maxBytes = 10 * 1024 * 1024
  if (file.size > maxBytes) {
    fileError.value = '单个文件不能超过 10MB'
    event.target.value = ''
    return
  }
  fileError.value = ''
  const buffer = await file.arrayBuffer()
  const bytes = new Uint8Array(buffer)
  let binary = ''
  bytes.forEach((b) => {
    binary += String.fromCharCode(b)
  })
  const base64 = btoa(binary)
  const next = props.rows.map((row, i) =>
    i === index
      ? {
          ...row,
          type: 'file',
          fileName: file.name,
          fileBase64: base64,
          value: file.name,
        }
      : row,
  )
  emit('update:rows', next)
}
</script>

<template>
  <div class="kv" :class="{ 'with-type': showType }">
    <div class="kv-head">
      <span></span>
      <span>Key</span>
      <span>Value</span>
      <span v-if="showType">Type</span>
      <span></span>
    </div>
    <div v-for="(row, index) in rows" :key="index" class="kv-row">
      <input type="checkbox" :checked="row.enabled" @change="patch(index, 'enabled', $event.target.checked)" />
      <input :value="row.key" placeholder="Key" @input="patch(index, 'key', $event.target.value)" />
      <template v-if="showType && row.type === 'file'">
        <input type="file" @change="onFile(index, $event)" />
      </template>
      <input
        v-else
        :value="row.value"
        placeholder="Value"
        @input="patch(index, 'value', $event.target.value)"
      />
      <select
        v-if="showType"
        :value="row.type || 'text'"
        @change="patch(index, 'type', $event.target.value)"
      >
        <option value="text">Text</option>
        <option value="file">File</option>
      </select>
      <button type="button" class="link" @click="removeRow(index)">删</button>
    </div>
    <button type="button" @click="addRow">添加</button>
    <p v-if="fileError" class="file-error">{{ fileError }}</p>
  </div>
</template>

<style scoped>
.kv-head,
.kv-row {
  display: grid;
  grid-template-columns: 28px 1fr 1.4fr 40px;
  gap: 0.4rem;
  align-items: center;
  margin-bottom: 0.35rem;
}

.with-type .kv-head,
.with-type .kv-row {
  grid-template-columns: 28px 1fr 1.4fr 80px 40px;
}

.kv input[type='text'],
.kv input:not([type]),
.kv select {
  width: 100%;
  padding: 0.35rem 0.5rem;
  border: 1px solid #d1d5db;
  border-radius: 4px;
}

.link {
  border: none;
  background: transparent;
  color: #b91c1c;
  padding: 0;
}

button {
  margin-top: 0.35rem;
  padding: 0.3rem 0.7rem;
  border: 1px solid #d1d5db;
  border-radius: 4px;
  background: #fff;
}

.file-error {
  margin: 0.4rem 0 0;
  color: #b91c1c;
  font-size: 0.85rem;
}
</style>
