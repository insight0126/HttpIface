<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'

const props = defineProps({
  tabs: { type: Array, required: true },
  activeId: { type: String, required: true },
})

const emit = defineEmits(['select', 'close', 'close-all', 'close-others', 'close-right', 'add'])

const titleOf = (tab) => (tab.request?.name || '').trim() || 'Untitled Request'

const menu = ref(null)
const menuVisible = ref(false)
const menuX = ref(0)
const menuY = ref(0)
const menuTabId = ref(null)

const menuTabIndex = computed(() =>
  props.tabs.findIndex((tab) => tab.id === menuTabId.value),
)

const canCloseOthers = computed(() => props.tabs.length > 1)
const canCloseRight = computed(() => {
  const idx = menuTabIndex.value
  return idx >= 0 && idx < props.tabs.length - 1
})

const openMenu = (event, tabId) => {
  event.preventDefault()
  menuTabId.value = tabId
  menuX.value = event.clientX
  menuY.value = event.clientY
  menuVisible.value = true
  nextTick(clampMenu)
}

const clampMenu = () => {
  const el = menu.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  const pad = 8
  if (rect.right > window.innerWidth - pad) {
    menuX.value = Math.max(pad, window.innerWidth - rect.width - pad)
  }
  if (rect.bottom > window.innerHeight - pad) {
    menuY.value = Math.max(pad, window.innerHeight - rect.height - pad)
  }
}

const closeMenu = () => {
  menuVisible.value = false
  menuTabId.value = null
}

const run = (action) => {
  const id = menuTabId.value
  closeMenu()
  if (!id) return
  if (action === 'close') emit('close', id)
  else if (action === 'close-all') emit('close-all')
  else if (action === 'close-others') emit('close-others', id)
  else if (action === 'close-right') emit('close-right', id)
}

const onDocPointer = (event) => {
  if (!menuVisible.value) return
  const el = menu.value
  if (el && el.contains(event.target)) return
  closeMenu()
}

const onKeydown = (event) => {
  if (event.key === 'Escape') closeMenu()
}

onMounted(() => {
  document.addEventListener('pointerdown', onDocPointer, true)
  document.addEventListener('keydown', onKeydown)
  window.addEventListener('resize', closeMenu)
  window.addEventListener('scroll', closeMenu, true)
})

onUnmounted(() => {
  document.removeEventListener('pointerdown', onDocPointer, true)
  document.removeEventListener('keydown', onKeydown)
  window.removeEventListener('resize', closeMenu)
  window.removeEventListener('scroll', closeMenu, true)
})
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
        @contextmenu="openMenu($event, tab.id)"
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

    <Teleport to="body">
      <ul
        v-if="menuVisible"
        ref="menu"
        class="tab-menu"
        role="menu"
        :style="{ left: `${menuX}px`, top: `${menuY}px` }"
        @contextmenu.prevent
      >
        <li role="menuitem">
          <button type="button" @click="run('close')">关闭</button>
        </li>
        <li role="menuitem">
          <button type="button" :disabled="!canCloseOthers" @click="run('close-others')">
            关闭其他
          </button>
        </li>
        <li role="menuitem">
          <button type="button" :disabled="!canCloseRight" @click="run('close-right')">
            关闭右侧
          </button>
        </li>
        <li class="sep" aria-hidden="true" />
        <li role="menuitem">
          <button type="button" @click="run('close-all')">全部关闭</button>
        </li>
      </ul>
    </Teleport>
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

<style>
.tab-menu {
  position: fixed;
  z-index: 3000;
  min-width: 148px;
  margin: 0;
  padding: 0.3rem 0;
  list-style: none;
  background: #fff;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.tab-menu li.sep {
  height: 1px;
  margin: 0.3rem 0;
  background: #eee;
}

.tab-menu button {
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

.tab-menu button:hover:not(:disabled) {
  background: #fff3ee;
  color: #c45c1a;
}

.tab-menu button:disabled {
  color: #bbb;
  cursor: not-allowed;
}
</style>
