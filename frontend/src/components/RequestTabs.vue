<script setup>
defineProps({
  tabs: { type: Array, required: true },
  activeId: { type: String, required: true },
})

const emit = defineEmits(['select', 'close', 'add'])

const titleOf = (tab) => (tab.request?.name || '').trim() || 'Untitled Request'
</script>

<template>
  <div class="request-tabs" aria-label="请求标签">
    <div class="tab-scroll">
      <button
        v-for="tab in tabs"
        :key="tab.id"
        type="button"
        class="tab"
        :class="{ active: tab.id === activeId }"
        :title="titleOf(tab)"
        @click="emit('select', tab.id)"
      >
        <em :class="(tab.request?.method || '').toLowerCase()">{{ tab.request?.method || 'GET' }}</em>
        <span class="name">{{ titleOf(tab) }}</span>
        <span v-if="tab.dirty" class="dot" aria-hidden="true" />
        <span
          class="close"
          title="关闭"
          @click.stop="emit('close', tab.id)"
        >×</span>
      </button>
    </div>
    <button type="button" class="add" title="新建请求标签" @click="emit('add')">+</button>
  </div>
</template>

<style scoped>
.request-tabs {
  display: flex;
  align-items: stretch;
  height: 36px;
  background: #f3f3f3;
  border-bottom: 1px solid #e5e5e5;
  flex-shrink: 0;
}

.tab-scroll {
  flex: 1;
  display: flex;
  min-width: 0;
  overflow-x: auto;
}

.tab {
  display: flex;
  align-items: center;
  gap: 0.4rem;
  max-width: 220px;
  padding: 0 0.45rem 0 0.7rem;
  border: none;
  border-right: 1px solid #e5e5e5;
  background: transparent;
  cursor: pointer;
  color: #555;
  flex-shrink: 0;
}

.tab:hover {
  background: #ececec;
}

.tab.active {
  background: #fff;
  color: #222;
  box-shadow: inset 0 -2px 0 #ff6c37;
}

.tab em {
  font-style: normal;
  font-size: 0.68rem;
  font-weight: 700;
}

.tab em.get { color: #007f4e; }
.tab em.post { color: #c97b00; }
.tab em.put { color: #0055aa; }
.tab em.delete { color: #c0392b; }
.tab em.patch { color: #8e44ad; }
.tab em.head,
.tab em.options { color: #666; }

.name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 0.8rem;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ff6c37;
  flex-shrink: 0;
}

.close {
  width: 18px;
  height: 18px;
  line-height: 16px;
  border-radius: 3px;
  color: #888;
  font-size: 1rem;
}

.close:hover {
  background: #e5e5e5;
  color: #111;
}

.add {
  width: 36px;
  border: none;
  border-left: 1px solid #e5e5e5;
  background: transparent;
  cursor: pointer;
  font-size: 1.1rem;
  color: #666;
  flex-shrink: 0;
}

.add:hover {
  background: #ececec;
  color: #ff6c37;
}
</style>
