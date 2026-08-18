<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  collections: { type: Array, required: true },
  requestsByCollection: { type: Object, required: true },
  expandedIds: { type: Object, required: true },
  selectedCollectionId: { type: [Number, String], default: null },
  currentRequestId: { type: [Number, String], default: null },
  showNewCollection: { type: Boolean, default: false },
  newCollectionName: { type: String, default: '' },
  pendingDeleteCollectionId: { type: [Number, String], default: null },
  pendingDeleteRequestId: { type: [Number, String], default: null },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits([
  'update:newCollectionName',
  'open-create',
  'cancel-create',
  'create',
  'toggle-expand',
  'select-request',
  'ask-delete',
  'cancel-delete',
  'confirm-delete',
  'ask-delete-request',
  'cancel-delete-request',
  'confirm-delete-request',
])

const search = ref('')

const filteredCollections = computed(() => {
  const q = search.value.trim().toLowerCase()
  if (!q) return props.collections
  return props.collections.filter((c) => (c.name || '').toLowerCase().includes(q))
})

const isExpanded = (id) => !!props.expandedIds[id]
</script>

<template>
  <aside class="list-panel" aria-label="集合列表">
    <div class="list-head">
      <strong>Collections</strong>
      <button type="button" class="icon-btn" title="新建集合" @click="emit('open-create')">+</button>
    </div>
    <div class="list-toolbar">
      <input
        v-model="search"
        class="search"
        type="search"
        placeholder="Search collections"
      />
    </div>

    <div v-if="showNewCollection" class="inline-form">
      <input
        :value="newCollectionName"
        placeholder="集合名称"
        maxlength="100"
        @input="emit('update:newCollectionName', $event.target.value)"
        @keyup.enter="emit('create')"
      />
      <div class="inline-actions">
        <button type="button" class="primary" :disabled="busy" @click="emit('create')">确定</button>
        <button type="button" :disabled="busy" @click="emit('cancel-create')">取消</button>
      </div>
    </div>

    <div v-if="pendingDeleteCollectionId != null" class="confirm-bar">
      <span>确认删除该集合及其请求？</span>
      <div class="inline-actions">
        <button type="button" class="danger" :disabled="busy" @click="emit('confirm-delete')">删除</button>
        <button type="button" :disabled="busy" @click="emit('cancel-delete')">取消</button>
      </div>
    </div>

    <div v-else-if="pendingDeleteRequestId != null" class="confirm-bar">
      <span>确认删除该请求？</span>
      <div class="inline-actions">
        <button type="button" class="danger" :disabled="busy" @click="emit('confirm-delete-request')">删除</button>
        <button type="button" :disabled="busy" @click="emit('cancel-delete-request')">取消</button>
      </div>
    </div>

    <div class="list-scroll">
      <div v-for="c in filteredCollections" :key="c.id" class="tree-block">
        <div
          class="collection-row"
          :class="{ active: selectedCollectionId === c.id }"
          @click="emit('toggle-expand', c.id)"
        >
          <span class="chevron">{{ isExpanded(c.id) ? '∨' : '>' }}</span>
          <span class="name">{{ c.name }}</span>
          <button type="button" class="link" @click.stop="emit('ask-delete', c.id)">删</button>
        </div>
        <div v-if="isExpanded(c.id)" class="request-list">
          <div
            v-for="r in requestsByCollection[c.id] || []"
            :key="r.id"
            class="request-row"
            :class="{ active: currentRequestId === r.id }"
            @click="emit('select-request', r)"
          >
            <em :class="(r.method || '').toLowerCase()">{{ r.method }}</em>
            <span>{{ r.name }}</span>
            <button type="button" class="link" @click.stop="emit('ask-delete-request', r.id)">删</button>
          </div>
          <div v-if="!(requestsByCollection[c.id] || []).length" class="empty-hint">暂无请求</div>
        </div>
      </div>
      <div v-if="!filteredCollections.length" class="empty-hint pad">暂无集合，点击 + 创建</div>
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

.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.7rem 0.65rem 0.2rem;
}

.list-head strong {
  font-size: 0.95rem;
}

.list-toolbar {
  display: flex;
  gap: 0.4rem;
  padding: 0.45rem 0.65rem 0.65rem;
  border-bottom: 1px solid #eee;
}

.icon-btn {
  width: 32px;
  height: 32px;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  font-size: 1.1rem;
  line-height: 1;
  cursor: pointer;
}

.icon-btn:hover {
  border-color: #ff6c37;
  color: #ff6c37;
}

.search {
  flex: 1;
  min-width: 0;
  height: 32px;
  border: 1px solid #ddd;
  border-radius: 4px;
  padding: 0 0.55rem;
  font: inherit;
}

.list-scroll {
  flex: 1;
  overflow: auto;
  padding: 0.35rem 0;
}

.collection-row,
.request-row {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.45rem 0.65rem;
  cursor: pointer;
  font-size: 0.9rem;
}

.collection-row:hover,
.request-row:hover {
  background: #f7f7f7;
}

.collection-row.active,
.request-row.active {
  background: #fff3ee;
}

.chevron {
  width: 12px;
  color: #888;
  font-size: 0.75rem;
}

.name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.request-list {
  padding-left: 0.9rem;
}

.request-row span {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.request-row em {
  font-style: normal;
  font-size: 0.7rem;
  font-weight: 700;
  min-width: 42px;
}

.request-row em.get { color: #007f4e; }
.request-row em.post { color: #c97b00; }
.request-row em.put { color: #0055aa; }
.request-row em.delete { color: #c0392b; }
.request-row em.patch { color: #8e44ad; }

.link {
  border: none;
  background: transparent;
  color: #b91c1c;
  cursor: pointer;
  font-size: 0.8rem;
}

.inline-form,
.confirm-bar {
  margin: 0.5rem 0.65rem;
  padding: 0.55rem;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  background: #fafafa;
}

.inline-form input {
  width: 100%;
  padding: 0.4rem 0.5rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  font: inherit;
}

.inline-actions {
  display: flex;
  gap: 0.35rem;
  margin-top: 0.45rem;
}

.inline-actions button,
.confirm-bar button {
  padding: 0.3rem 0.65rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.inline-actions .primary {
  background: #ff6c37;
  border-color: #ff6c37;
  color: #fff;
}

.inline-actions .danger {
  background: #b91c1c;
  border-color: #b91c1c;
  color: #fff;
}

.confirm-bar span {
  display: block;
  font-size: 0.85rem;
  color: #444;
}

.empty-hint {
  padding: 0.4rem 0.65rem 0.6rem 1.6rem;
  color: #999;
  font-size: 0.85rem;
}

.empty-hint.pad {
  padding: 1rem 0.85rem;
}
</style>
