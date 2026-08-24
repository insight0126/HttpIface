<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'

const props = defineProps({
  collections: { type: Array, required: true },
  requestsByCollection: { type: Object, required: true },
  foldersByCollection: { type: Object, required: true },
  expandedIds: { type: Object, required: true },
  expandedFolderIds: { type: Object, required: true },
  selectedCollectionId: { type: [Number, String], default: null },
  selectedFolderId: { type: [Number, String], default: null },
  currentRequestId: { type: [Number, String], default: null },
  showNewCollection: { type: Boolean, default: false },
  newCollectionName: { type: String, default: '' },
  newFolderCollectionId: { type: [Number, String], default: null },
  newFolderName: { type: String, default: '' },
  pendingDeleteCollectionId: { type: [Number, String], default: null },
  pendingDeleteFolderId: { type: [Number, String], default: null },
  pendingDeleteRequestId: { type: [Number, String], default: null },
  hasCopiedRequest: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits([
  'update:newCollectionName',
  'update:newFolderName',
  'open-create',
  'cancel-create',
  'create',
  'open-create-folder',
  'cancel-create-folder',
  'create-folder',
  'toggle-expand',
  'toggle-folder',
  'select-folder',
  'select-request',
  'new-request',
  'copy-request',
  'paste-request',
  'move-request',
  'ask-delete',
  'cancel-delete',
  'confirm-delete',
  'ask-delete-folder',
  'cancel-delete-folder',
  'confirm-delete-folder',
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
const isFolderExpanded = (id) => !!props.expandedFolderIds[id]

const foldersOf = (collectionId) => props.foldersByCollection[collectionId] || []
const requestsOf = (collectionId) => props.requestsByCollection[collectionId] || []
const rootRequests = (collectionId) =>
  requestsOf(collectionId).filter((r) => r.folderId == null)
const folderRequests = (collectionId, folderId) =>
  requestsOf(collectionId).filter((r) => r.folderId == folderId)

const canMoveToSelected = (request) =>
  props.selectedFolderId != null && request.folderId != props.selectedFolderId

const canMoveToRoot = (request) =>
  props.selectedFolderId == null &&
  props.selectedCollectionId != null &&
  request.folderId != null &&
  // 仅当该请求属于当前选中集合时，才显示「移到根」
  Object.entries(props.requestsByCollection).some(
    ([cid, list]) =>
      Number(cid) === Number(props.selectedCollectionId) &&
      (list || []).some((item) => item.id === request.id),
  )

/** @type {import('vue').Ref<'collection'|'folder'|'request'|null>} */
const menuKind = ref(null)
const menu = ref(null)
const menuVisible = ref(false)
const menuX = ref(0)
const menuY = ref(0)
const menuCollectionId = ref(null)
const menuFolderId = ref(null)
const menuRequest = ref(null)

const menuCanMoveToSelected = computed(() =>
  menuKind.value === 'request' && menuRequest.value
    ? canMoveToSelected(menuRequest.value)
    : false,
)
const menuCanMoveToRoot = computed(() =>
  menuKind.value === 'request' && menuRequest.value
    ? canMoveToRoot(menuRequest.value)
    : false,
)

const openCtxMenu = (event, kind, { collectionId, folderId = null, request = null }) => {
  event.preventDefault()
  event.stopPropagation()
  if (props.busy) return
  menuKind.value = kind
  menuCollectionId.value = collectionId
  menuFolderId.value = folderId
  menuRequest.value = request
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

const closeCtxMenu = () => {
  menuVisible.value = false
  menuKind.value = null
  menuCollectionId.value = null
  menuFolderId.value = null
  menuRequest.value = null
}

const runMenu = (action) => {
  const kind = menuKind.value
  const collectionId = menuCollectionId.value
  const folderId = menuFolderId.value
  const request = menuRequest.value
  closeCtxMenu()
  if (collectionId == null || !kind) return

  if (action === 'new-request') {
    emit('new-request', { collectionId, folderId: folderId ?? null })
  } else if (action === 'new-folder') {
    emit('open-create-folder', collectionId)
  } else if (action === 'paste') {
    if (!props.hasCopiedRequest) return
    emit('paste-request', { collectionId, folderId: folderId ?? null })
  } else if (action === 'copy') {
    if (kind === 'request' && request) emit('copy-request', request)
  } else if (action === 'move-selected') {
    if (kind === 'request' && request) {
      emit('move-request', {
        request,
        collectionId,
        folderId: props.selectedFolderId,
      })
    }
  } else if (action === 'move-root') {
    if (kind === 'request' && request) {
      emit('move-request', {
        request,
        collectionId,
        folderId: null,
      })
    }
  }
}

const onDocPointer = (event) => {
  if (!menuVisible.value) return
  const el = menu.value
  if (el && el.contains(event.target)) return
  closeCtxMenu()
}

const onMenuKeydown = (event) => {
  if (event.key === 'Escape') closeCtxMenu()
}

onMounted(() => {
  document.addEventListener('pointerdown', onDocPointer, true)
  document.addEventListener('keydown', onMenuKeydown)
  window.addEventListener('resize', closeCtxMenu)
  window.addEventListener('scroll', closeCtxMenu, true)
})

onUnmounted(() => {
  document.removeEventListener('pointerdown', onDocPointer, true)
  document.removeEventListener('keydown', onMenuKeydown)
  window.removeEventListener('resize', closeCtxMenu)
  window.removeEventListener('scroll', closeCtxMenu, true)
})

const dragPayload = ref(null)
const dropTargetKey = ref(null)

const targetKey = (collectionId, folderId) =>
  `${collectionId}:${folderId == null ? 'root' : folderId}`

const onDragStart = (event, request, collectionId) => {
  if (props.busy) {
    event.preventDefault()
    return
  }
  const payload = {
    requestId: request.id,
    sourceCollectionId: collectionId,
    sourceFolderId: request.folderId ?? null,
  }
  dragPayload.value = payload
  event.dataTransfer.effectAllowed = 'move'
  event.dataTransfer.setData('application/x-httpiface-request', JSON.stringify(payload))
  event.dataTransfer.setData('text/plain', request.name || String(request.id))
}

const onDragEnd = () => {
  dragPayload.value = null
  dropTargetKey.value = null
}

const onDragOverTarget = (event, collectionId, folderId) => {
  if (!dragPayload.value && !event.dataTransfer?.types?.includes('application/x-httpiface-request')) {
    return
  }
  event.preventDefault()
  event.dataTransfer.dropEffect = 'move'
  dropTargetKey.value = targetKey(collectionId, folderId)
}

const onDragLeaveTarget = (event, collectionId, folderId) => {
  const key = targetKey(collectionId, folderId)
  if (dropTargetKey.value === key) {
    // 仅当真正离开当前目标时清除（避免子元素触发 leave）
    const related = event.relatedTarget
    if (!(related instanceof Node) || !event.currentTarget.contains(related)) {
      dropTargetKey.value = null
    }
  }
}

const onDropTarget = (event, collectionId, folderId) => {
  event.preventDefault()
  event.stopPropagation()
  let payload = dragPayload.value
  if (!payload) {
    try {
      payload = JSON.parse(event.dataTransfer.getData('application/x-httpiface-request'))
    } catch {
      payload = null
    }
  }
  dropTargetKey.value = null
  dragPayload.value = null
  if (!payload?.requestId) return
  const samePlace =
    Number(payload.sourceCollectionId) === Number(collectionId) &&
    (payload.sourceFolderId ?? null) == (folderId ?? null)
  if (samePlace) return
  emit('move-request', {
    request: { id: payload.requestId },
    collectionId,
    folderId: folderId ?? null,
    sourceCollectionId: payload.sourceCollectionId,
  })
}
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

    <div v-else-if="newFolderCollectionId != null" class="inline-form">
      <input
        :value="newFolderName"
        placeholder="文件夹名称（如：登录校验）"
        maxlength="100"
        @input="emit('update:newFolderName', $event.target.value)"
        @keyup.enter="emit('create-folder')"
      />
      <div class="inline-actions">
        <button type="button" class="primary" :disabled="busy" @click="emit('create-folder')">确定</button>
        <button type="button" :disabled="busy" @click="emit('cancel-create-folder')">取消</button>
      </div>
    </div>

    <div v-if="pendingDeleteCollectionId != null" class="confirm-bar">
      <span>确认删除该集合及其文件夹与请求？</span>
      <div class="inline-actions">
        <button type="button" class="danger" :disabled="busy" @click="emit('confirm-delete')">删除</button>
        <button type="button" :disabled="busy" @click="emit('cancel-delete')">取消</button>
      </div>
    </div>

    <div v-else-if="pendingDeleteFolderId != null" class="confirm-bar">
      <span>确认删除该文件夹？其中请求会移到集合根下。</span>
      <div class="inline-actions">
        <button type="button" class="danger" :disabled="busy" @click="emit('confirm-delete-folder')">删除</button>
        <button type="button" :disabled="busy" @click="emit('cancel-delete-folder')">取消</button>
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
          :class="{
            active: selectedCollectionId === c.id && selectedFolderId == null,
            'drop-target': dropTargetKey === targetKey(c.id, null),
          }"
          title="右键：新建请求 / 文件夹 / 粘贴"
          @click="emit('toggle-expand', c.id)"
          @contextmenu="openCtxMenu($event, 'collection', { collectionId: c.id })"
          @dragover="onDragOverTarget($event, c.id, null)"
          @dragleave="onDragLeaveTarget($event, c.id, null)"
          @drop="onDropTarget($event, c.id, null)"
        >
          <span class="chevron">{{ isExpanded(c.id) ? '∨' : '>' }}</span>
          <span class="name">{{ c.name }}</span>
          <button type="button" class="link danger" @click.stop="emit('ask-delete', c.id)">删</button>
        </div>

        <div v-if="isExpanded(c.id)" class="children">
          <div v-for="f in foldersOf(c.id)" :key="'f-' + f.id" class="folder-block">
            <div
              class="folder-row"
              :class="{
                active: selectedFolderId === f.id,
                'drop-target': dropTargetKey === targetKey(c.id, f.id),
              }"
              title="右键：新建请求 / 粘贴"
              @click="emit('toggle-folder', f.id); emit('select-folder', { collectionId: c.id, folderId: f.id })"
              @contextmenu="openCtxMenu($event, 'folder', { collectionId: c.id, folderId: f.id })"
              @dragover="onDragOverTarget($event, c.id, f.id)"
              @dragleave="onDragLeaveTarget($event, c.id, f.id)"
              @drop="onDropTarget($event, c.id, f.id)"
            >
              <span class="chevron">{{ isFolderExpanded(f.id) ? '∨' : '>' }}</span>
              <span class="folder-icon" aria-hidden="true">📁</span>
              <span class="name">{{ f.name }}</span>
              <button
                type="button"
                class="link danger"
                @click.stop="emit('ask-delete-folder', f.id)"
              >
                删
              </button>
            </div>
            <div v-if="isFolderExpanded(f.id)" class="request-list nested">
              <div
                v-for="r in folderRequests(c.id, f.id)"
                :key="r.id"
                class="request-row"
                :class="{ active: currentRequestId === r.id, dragging: dragPayload?.requestId === r.id }"
                draggable="true"
                title="拖拽移动；右键复制/粘贴/移动"
                @click="emit('select-request', r)"
                @contextmenu="openCtxMenu($event, 'request', { collectionId: c.id, folderId: f.id, request: r })"
                @dragstart="onDragStart($event, r, c.id)"
                @dragend="onDragEnd"
              >
                <em :class="(r.method || '').toLowerCase()">{{ r.method }}</em>
                <span>{{ r.name }}</span>
                <button
                  type="button"
                  class="link danger"
                  @click.stop="emit('ask-delete-request', r.id)"
                >
                  删
                </button>
              </div>
              <div v-if="!folderRequests(c.id, f.id).length" class="empty-hint">文件夹为空</div>
            </div>
          </div>

          <div
            v-for="r in rootRequests(c.id)"
            :key="r.id"
            class="request-row"
            :class="{ active: currentRequestId === r.id, dragging: dragPayload?.requestId === r.id }"
            draggable="true"
            title="拖拽移动；右键复制/粘贴/移动"
            @click="emit('select-request', r)"
            @contextmenu="openCtxMenu($event, 'request', { collectionId: c.id, folderId: null, request: r })"
            @dragstart="onDragStart($event, r, c.id)"
            @dragend="onDragEnd"
          >
            <em :class="(r.method || '').toLowerCase()">{{ r.method }}</em>
            <span>{{ r.name }}</span>
            <button
              type="button"
              class="link danger"
              @click.stop="emit('ask-delete-request', r.id)"
            >
              删
            </button>
          </div>

          <div
            v-if="!foldersOf(c.id).length && !rootRequests(c.id).length"
            class="empty-hint"
          >
            暂无请求，可右键集合新建文件夹或请求
          </div>
        </div>
      </div>
      <div v-if="!filteredCollections.length" class="empty-hint pad">暂无集合，点击 + 创建</div>
    </div>

    <Teleport to="body">
      <ul
        v-if="menuVisible"
        ref="menu"
        class="tree-ctx-menu"
        role="menu"
        :style="{ left: `${menuX}px`, top: `${menuY}px` }"
        @contextmenu.prevent
      >
        <template v-if="menuKind === 'collection'">
          <li role="menuitem">
            <button type="button" @click="runMenu('new-request')">新建请求</button>
          </li>
          <li role="menuitem">
            <button type="button" @click="runMenu('new-folder')">新建文件夹</button>
          </li>
          <li class="sep" aria-hidden="true" />
          <li role="menuitem">
            <button
              type="button"
              :disabled="!hasCopiedRequest"
              :title="hasCopiedRequest ? '粘贴到集合根下' : '请先复制一个请求'"
              @click="runMenu('paste')"
            >
              粘贴
            </button>
          </li>
        </template>

        <template v-else-if="menuKind === 'folder'">
          <li role="menuitem">
            <button type="button" @click="runMenu('new-request')">新建请求</button>
          </li>
          <li class="sep" aria-hidden="true" />
          <li role="menuitem">
            <button
              type="button"
              :disabled="!hasCopiedRequest"
              :title="hasCopiedRequest ? '粘贴到此文件夹' : '请先复制一个请求'"
              @click="runMenu('paste')"
            >
              粘贴
            </button>
          </li>
        </template>

        <template v-else-if="menuKind === 'request'">
          <li role="menuitem">
            <button type="button" @click="runMenu('copy')">复制</button>
          </li>
          <li role="menuitem">
            <button
              type="button"
              :disabled="!hasCopiedRequest"
              :title="hasCopiedRequest ? '粘贴到同一位置' : '请先复制一个请求'"
              @click="runMenu('paste')"
            >
              粘贴
            </button>
          </li>
          <li role="menuitem">
            <button type="button" @click="runMenu('new-request')">新建请求</button>
          </li>
          <li class="sep" aria-hidden="true" />
          <li v-if="menuCanMoveToSelected" role="menuitem">
            <button type="button" @click="runMenu('move-selected')">移入当前选中文件夹</button>
          </li>
          <li v-if="menuCanMoveToRoot" role="menuitem">
            <button type="button" @click="runMenu('move-root')">移到集合根下</button>
          </li>
          <li v-if="!menuCanMoveToSelected && !menuCanMoveToRoot" role="menuitem">
            <button type="button" disabled title="先选中目标文件夹，或拖拽到目标位置">移动…</button>
          </li>
        </template>
      </ul>
    </Teleport>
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
.folder-row,
.request-row {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  padding: 0.45rem 0.65rem;
  cursor: pointer;
  font-size: 0.9rem;
}

.collection-row:hover,
.folder-row:hover,
.request-row:hover {
  background: #f7f7f7;
}

.collection-row.active,
.folder-row.active,
.request-row.active {
  background: #fff3ee;
}

.collection-row.drop-target,
.folder-row.drop-target {
  background: #ffe8dc;
  outline: 1px dashed #ff6c37;
  outline-offset: -1px;
}

.request-row.dragging {
  opacity: 0.45;
}

.request-row[draggable='true'] {
  cursor: grab;
}

.request-row[draggable='true']:active {
  cursor: grabbing;
}

.chevron {
  width: 12px;
  color: #888;
  font-size: 0.75rem;
  flex-shrink: 0;
}

.folder-icon {
  font-size: 0.85rem;
  flex-shrink: 0;
}

.name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.children {
  padding-left: 0.35rem;
}

.folder-block {
  margin: 0;
}

.request-list.nested {
  padding-left: 1.1rem;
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
  cursor: pointer;
  font-size: 0.8rem;
  padding: 0 0.15rem;
}

.link:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.link.danger {
  color: #b91c1c;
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

<style>
.tree-ctx-menu {
  position: fixed;
  z-index: 3000;
  min-width: 168px;
  margin: 0;
  padding: 0.3rem 0;
  list-style: none;
  background: #fff;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.tree-ctx-menu li.sep {
  height: 1px;
  margin: 0.3rem 0;
  background: #eee;
}

.tree-ctx-menu button {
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

.tree-ctx-menu button:hover:not(:disabled) {
  background: #fff3ee;
  color: #c45c1a;
}

.tree-ctx-menu button:disabled {
  color: #bbb;
  cursor: not-allowed;
}
</style>
