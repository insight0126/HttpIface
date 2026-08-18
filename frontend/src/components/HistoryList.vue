<script setup>
defineProps({
  history: { type: Array, required: true },
  pendingClearHistory: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits(['ask-clear', 'cancel-clear', 'confirm-clear', 'restore'])
</script>

<template>
  <aside class="list-panel" aria-label="历史列表">
    <div class="list-toolbar">
      <strong class="title">History</strong>
      <button
        v-if="!pendingClearHistory"
        type="button"
        class="text-btn"
        @click="emit('ask-clear')"
      >
        清空
      </button>
    </div>

    <div v-if="pendingClearHistory" class="confirm-bar">
      <span>确认清空全部历史？</span>
      <div class="inline-actions">
        <button type="button" class="danger" :disabled="busy" @click="emit('confirm-clear')">清空</button>
        <button type="button" :disabled="busy" @click="emit('cancel-clear')">取消</button>
      </div>
    </div>

    <div class="list-scroll">
      <div
        v-for="h in history"
        :key="h.id"
        class="history-row"
        @click="emit('restore', h.id)"
      >
        <div class="meta">
          <em :class="(h.method || '').toLowerCase()">{{ h.method }}</em>
          <strong :class="{ ok: h.statusCode > 0 && h.statusCode < 400 }">{{ h.statusCode || '-' }}</strong>
          <span>{{ h.elapsedMs }}ms</span>
        </div>
        <small>{{ h.url }}</small>
      </div>
      <div v-if="!history.length" class="empty-hint">暂无历史记录</div>
    </div>
  </aside>
</template>

<style scoped>
.list-panel {
  width: 280px;
  flex-shrink: 0;
  background: #fff;
  border-right: 1px solid #e5e5e5;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.75rem 0.85rem;
  border-bottom: 1px solid #eee;
}

.title {
  font-size: 0.95rem;
}

.text-btn {
  border: none;
  background: transparent;
  color: #ff6c37;
  cursor: pointer;
}

.list-scroll {
  flex: 1;
  overflow: auto;
}

.history-row {
  padding: 0.55rem 0.85rem;
  border-bottom: 1px solid #f3f3f3;
  cursor: pointer;
}

.history-row:hover {
  background: #f7f7f7;
}

.meta {
  display: flex;
  gap: 0.45rem;
  align-items: center;
  font-size: 0.85rem;
}

.meta em {
  font-style: normal;
  font-weight: 700;
  font-size: 0.7rem;
}

.meta em.get { color: #007f4e; }
.meta em.post { color: #c97b00; }
.meta em.put { color: #0055aa; }
.meta em.delete { color: #c0392b; }

.meta .ok {
  color: #007f4e;
}

.history-row small {
  display: block;
  margin-top: 0.2rem;
  color: #888;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.confirm-bar {
  margin: 0.5rem 0.65rem;
  padding: 0.55rem;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  background: #fafafa;
}

.confirm-bar span {
  display: block;
  font-size: 0.85rem;
}

.inline-actions {
  display: flex;
  gap: 0.35rem;
  margin-top: 0.45rem;
}

.inline-actions button {
  padding: 0.3rem 0.65rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.inline-actions .danger {
  background: #b91c1c;
  border-color: #b91c1c;
  color: #fff;
}

.empty-hint {
  padding: 1rem 0.85rem;
  color: #999;
  font-size: 0.9rem;
}
</style>
