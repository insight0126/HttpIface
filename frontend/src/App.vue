<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { AUTH_EXPIRED, api, cloneRequest, emptyRequest } from './api'
import NavRail from './components/NavRail.vue'
import CollectionList from './components/CollectionList.vue'
import HistoryList from './components/HistoryList.vue'
import PlaceholderPanel from './components/PlaceholderPanel.vue'
import RequestTabs from './components/RequestTabs.vue'
import RequestWorkspace from './components/RequestWorkspace.vue'
import LoginView from './views/LoginView.vue'
import ChangePasswordBar from './views/ChangePasswordBar.vue'
import UserAdmin from './views/UserAdmin.vue'

let tabSeq = 1
const nextTabId = () => `tab-${tabSeq++}`

const createTab = ({
  requestId = null,
  collectionId = null,
  historyId = null,
  request = emptyRequest(),
  response = null,
  configTab = 'params',
  dirty = false,
} = {}) => ({
  id: nextTabId(),
  requestId,
  collectionId,
  historyId,
  request: cloneRequest(request),
  response,
  configTab,
  dirty,
})

const isBlankTab = (tab) =>
  !!tab &&
  tab.requestId == null &&
  tab.historyId == null &&
  !tab.dirty &&
  !tab.response &&
  (tab.request?.name || 'Untitled Request') === 'Untitled Request'

const nav = ref('collections')
const collections = ref([])
const requestsByCollection = reactive({})
const expandedIds = reactive({})
const history = ref([])
const selectedCollectionId = ref(null)
const openTabs = ref([createTab()])
const activeTabId = ref(openTabs.value[0].id)
const busy = ref(false)
const message = ref('')
const syncingFromUrl = ref(false)
const showNewCollection = ref(false)
const newCollectionName = ref('')
const pendingDeleteCollectionId = ref(null)
const pendingDeleteRequestId = ref(null)
const pendingClearHistory = ref(false)
const authReady = ref(false)
const currentUser = ref(null)
const showPasswordForm = ref(false)

const currentTab = computed(
  () => openTabs.value.find((t) => t.id === activeTabId.value) || openTabs.value[0],
)
const currentRequestId = computed(() => currentTab.value?.requestId ?? null)
const isAdmin = computed(() => currentUser.value?.role === 'ADMIN')
const authEnabled = computed(() => currentUser.value?.authEnabled !== false)
const mustChangePassword = computed(() => !!currentUser.value?.mustChangePassword)

const notify = (text) => {
  message.value = text
}

const patchTab = (id, partial) => {
  openTabs.value = openTabs.value.map((tab) => (tab.id === id ? { ...tab, ...partial } : tab))
}

const activateTab = (id) => {
  const tab = openTabs.value.find((t) => t.id === id)
  if (!tab) return
  activeTabId.value = id
  if (tab.collectionId) {
    selectedCollectionId.value = tab.collectionId
  }
}

const addTab = (tab, { reuseBlank = false } = {}) => {
  if (reuseBlank && isBlankTab(currentTab.value)) {
    const id = currentTab.value.id
    openTabs.value = openTabs.value.map((item) =>
      item.id === id ? { ...tab, id } : item,
    )
    activateTab(id)
    return
  }
  openTabs.value = [...openTabs.value, tab]
  activateTab(tab.id)
}

const closeTab = (id) => {
  const idx = openTabs.value.findIndex((t) => t.id === id)
  if (idx < 0) return
  if (openTabs.value.length === 1) {
    const blank = createTab({ collectionId: selectedCollectionId.value })
    openTabs.value = [blank]
    activeTabId.value = blank.id
    return
  }
  const nextTabs = openTabs.value.filter((t) => t.id !== id)
  openTabs.value = nextTabs
  if (activeTabId.value === id) {
    const neighbor = nextTabs[Math.max(0, idx - 1)]
    activateTab(neighbor.id)
  }
}

const closeTabsMatching = (predicate) => {
  const kept = openTabs.value.filter((tab) => !predicate(tab))
  if (!kept.length) {
    const blank = createTab({ collectionId: selectedCollectionId.value })
    openTabs.value = [blank]
    activeTabId.value = blank.id
    return
  }
  const lostActive = !kept.some((tab) => tab.id === activeTabId.value)
  openTabs.value = kept
  if (lostActive) {
    activateTab(kept[kept.length - 1].id)
  }
}

const refreshCollections = async () => {
  collections.value = await api.listCollections()
}

const refreshHistory = async () => {
  history.value = await api.listHistory()
}

const loadCollectionRequests = async (id) => {
  const list = await api.listRequests(id)
  requestsByCollection[id] = list
  return list
}

const toggleExpand = async (id) => {
  selectedCollectionId.value = id
  const next = !expandedIds[id]
  expandedIds[id] = next
  if (next && !requestsByCollection[id]) {
    try {
      await loadCollectionRequests(id)
    } catch (e) {
      notify(e.message)
    }
  }
}

const newRequest = () => {
  addTab(createTab({ collectionId: selectedCollectionId.value }))
  nav.value = 'collections'
}

const loadRequest = async (item) => {
  const existing = openTabs.value.find((t) => t.requestId === item.id)
  if (existing) {
    activateTab(existing.id)
    return
  }
  try {
    const detail = await api.getRequest(item.id)
    selectedCollectionId.value = detail.collectionId
    addTab(
      createTab({
        requestId: detail.id,
        collectionId: detail.collectionId,
        request: detail.request,
      }),
      { reuseBlank: true },
    )
  } catch (e) {
    notify(e.message)
  }
}

const openCreateCollection = () => {
  showNewCollection.value = true
  newCollectionName.value = ''
  pendingDeleteCollectionId.value = null
  pendingDeleteRequestId.value = null
}

const createCollection = async () => {
  const name = newCollectionName.value.trim()
  if (!name) {
    notify('请输入集合名称')
    return
  }
  try {
    busy.value = true
    const created = await api.createCollection(name)
    showNewCollection.value = false
    newCollectionName.value = ''
    await refreshCollections()
    expandedIds[created.id] = true
    selectedCollectionId.value = created.id
    requestsByCollection[created.id] = []
    notify(`已创建集合：${created.name}`)
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const confirmDeleteCollection = async () => {
  const id = pendingDeleteCollectionId.value
  if (id == null) return
  try {
    busy.value = true
    await api.deleteCollection(id)
    pendingDeleteCollectionId.value = null
    delete expandedIds[id]
    delete requestsByCollection[id]
    if (selectedCollectionId.value === id) {
      selectedCollectionId.value = null
    }
    closeTabsMatching((tab) => tab.collectionId === id)
    await refreshCollections()
    notify('集合已删除')
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const confirmDeleteRequest = async () => {
  const id = pendingDeleteRequestId.value
  if (id == null) return
  let collectionId = selectedCollectionId.value
  for (const [cid, list] of Object.entries(requestsByCollection)) {
    if ((list || []).some((item) => item.id === id)) {
      collectionId = Number(cid)
      break
    }
  }
  try {
    busy.value = true
    await api.deleteRequest(id)
    pendingDeleteRequestId.value = null
    closeTabsMatching((tab) => tab.requestId === id)
    if (collectionId) {
      await loadCollectionRequests(collectionId)
    }
    notify('请求已删除')
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const saveCurrent = async () => {
  const tab = currentTab.value
  const collectionId = tab.collectionId || selectedCollectionId.value
  if (!collectionId) {
    notify('请先在左侧展开或选中一个集合')
    return
  }
  try {
    busy.value = true
    const saved = await api.saveRequest(collectionId, tab.request, tab.requestId)
    patchTab(tab.id, {
      requestId: saved.id,
      collectionId,
      dirty: false,
    })
    selectedCollectionId.value = collectionId
    await loadCollectionRequests(collectionId)
    notify('已保存')
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const sendRequest = async () => {
  const tab = currentTab.value
  try {
    busy.value = true
    notify('')
    const response = await api.send(tab.request, true)
    patchTab(tab.id, { response })
    await refreshHistory()
  } catch (e) {
    patchTab(tab.id, {
      response: {
        statusCode: 0,
        statusText: '',
        headers: {},
        body: '',
        bodyFormatted: '',
        elapsedMs: 0,
        sizeBytes: 0,
        truncated: false,
        errorMessage: e.message,
      },
    })
  } finally {
    busy.value = false
  }
}

const restoreHistory = async (id) => {
  const existing = openTabs.value.find((t) => t.historyId === id)
  if (existing) {
    activateTab(existing.id)
    return
  }
  try {
    const detail = await api.getHistory(id)
    addTab(
      createTab({
        historyId: id,
        request: detail.request,
        response: detail.response,
      }),
      { reuseBlank: true },
    )
  } catch (e) {
    notify(e.message)
  }
}

const clearHistory = async () => {
  try {
    busy.value = true
    await api.clearHistory()
    pendingClearHistory.value = false
    await refreshHistory()
    notify('历史已清空')
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const patchCurrentRequest = (next, extra = {}) => {
  const tab = currentTab.value
  patchTab(tab.id, { request: next, dirty: true, ...extra })
}

const patchRequest = (next) => {
  patchCurrentRequest(next)
}

const patchHeaders = (rows) => {
  patchCurrentRequest({ ...currentTab.value.request, headers: rows })
}

const patchQuery = (rows) => {
  patchCurrentRequest({ ...currentTab.value.request, query: rows })
}

const patchUrlencoded = (rows) => {
  const request = currentTab.value.request
  patchCurrentRequest({
    ...request,
    body: { ...request.body, urlencoded: rows },
  })
}

const patchFormData = (rows) => {
  const request = currentTab.value.request
  patchCurrentRequest({
    ...request,
    body: { ...request.body, formData: rows },
  })
}

const onUrlInput = (value) => {
  const request = { ...currentTab.value.request, url: value }
  syncingFromUrl.value = true
  try {
    const u = new URL(value)
    const pairs = []
    u.searchParams.forEach((v, k) => {
      pairs.push({
        key: k,
        value: v,
        enabled: true,
        type: 'text',
        fileName: null,
        fileBase64: null,
      })
    })
    if (pairs.length === 0) {
      pairs.push({
        key: '',
        value: '',
        enabled: true,
        type: 'text',
        fileName: null,
        fileBase64: null,
      })
    }
    patchCurrentRequest({ ...request, query: pairs })
  } catch {
    patchCurrentRequest(request)
  } finally {
    syncingFromUrl.value = false
  }
}

watch(
  () => currentTab.value?.request?.query,
  (query) => {
    if (syncingFromUrl.value || !query) return
    const tab = currentTab.value
    try {
      const base = tab.request.url.split('?')[0].split('#')[0]
      const hashIndex = tab.request.url.indexOf('#')
      const hash = hashIndex >= 0 ? tab.request.url.slice(hashIndex) : ''
      const params = new URLSearchParams()
      query
        .filter((r) => r.enabled && r.key)
        .forEach((r) => params.append(r.key, r.value || ''))
      const qs = params.toString()
      const nextUrl = qs ? `${base}?${qs}${hash}` : `${base}${hash}`
      if (nextUrl === tab.request.url) return
      patchTab(tab.id, {
        request: { ...tab.request, url: nextUrl },
        dirty: true,
      })
    } catch {
      // ignore
    }
  },
  { deep: true },
)

onMounted(async () => {
  window.addEventListener(AUTH_EXPIRED, onAuthExpired)
  try {
    const me = await api.me()
    await afterLogin(me)
  } catch {
    currentUser.value = null
  } finally {
    authReady.value = true
  }
})

onUnmounted(() => {
  window.removeEventListener(AUTH_EXPIRED, onAuthExpired)
})

const onAuthExpired = () => {
  currentUser.value = null
  showPasswordForm.value = false
}

const loadWorkspace = async () => {
  await refreshCollections()
  await refreshHistory()
  if (collections.value.length && !expandedIds[collections.value[0].id]) {
    await toggleExpand(collections.value[0].id)
  }
}

const afterLogin = async (user) => {
  currentUser.value = user
  showPasswordForm.value = !!user.mustChangePassword
  if (user.mustChangePassword) return
  try {
    await loadWorkspace()
  } catch (e) {
    notify(e.message)
  }
}

const onPasswordSaved = async (user) => {
  currentUser.value = user
  showPasswordForm.value = false
  notify('密码已更新')
  try {
    await loadWorkspace()
  } catch (e) {
    notify(e.message)
  }
}

const logout = async () => {
  try {
    await api.logout()
  } catch {
    // ignore
  }
  currentUser.value = null
  showPasswordForm.value = false
  nav.value = 'collections'
}

watch(isAdmin, (admin) => {
  if (!admin && nav.value === 'users') nav.value = 'collections'
})
</script>

<template>
  <div v-if="!authReady" class="boot">加载中…</div>
  <LoginView v-else-if="!currentUser" @logged-in="afterLogin" />
  <div v-else class="app-shell">
    <header class="topbar">
      <strong class="brand">HttpIface</strong>
      <button v-if="!mustChangePassword" type="button" class="ghost" @click="newRequest">New</button>
      <span v-if="message" class="toast">{{ message }}</span>
      <div class="user-area">
        <span class="username">{{ currentUser.displayName || currentUser.username }}</span>
        <button
          v-if="authEnabled && !mustChangePassword"
          type="button"
          class="ghost"
          @click="showPasswordForm = !showPasswordForm"
        >
          修改密码
        </button>
        <button v-if="authEnabled" type="button" class="ghost" @click="logout">退出</button>
      </div>
    </header>

    <ChangePasswordBar
      v-if="mustChangePassword || showPasswordForm"
      :forced="mustChangePassword"
      @saved="onPasswordSaved"
      @cancel="showPasswordForm = false"
    />

    <div v-if="!mustChangePassword" class="workspace">
      <NavRail :active="nav" :is-admin="isAdmin && authEnabled" @change="nav = $event" />

      <CollectionList
        v-if="nav === 'collections'"
        :collections="collections"
        :requests-by-collection="requestsByCollection"
        :expanded-ids="expandedIds"
        :selected-collection-id="selectedCollectionId"
        :current-request-id="currentRequestId"
        :show-new-collection="showNewCollection"
        :new-collection-name="newCollectionName"
        :pending-delete-collection-id="pendingDeleteCollectionId"
        :pending-delete-request-id="pendingDeleteRequestId"
        :busy="busy"
        @update:new-collection-name="newCollectionName = $event"
        @open-create="openCreateCollection"
        @cancel-create="showNewCollection = false"
        @create="createCollection"
        @toggle-expand="toggleExpand"
        @select-request="loadRequest"
        @ask-delete="pendingDeleteCollectionId = $event; pendingDeleteRequestId = null"
        @cancel-delete="pendingDeleteCollectionId = null"
        @confirm-delete="confirmDeleteCollection"
        @ask-delete-request="pendingDeleteRequestId = $event; pendingDeleteCollectionId = null"
        @cancel-delete-request="pendingDeleteRequestId = null"
        @confirm-delete-request="confirmDeleteRequest"
      />

      <HistoryList
        v-else-if="nav === 'history'"
        :history="history"
        :pending-clear-history="pendingClearHistory"
        :busy="busy"
        @ask-clear="pendingClearHistory = true"
        @cancel-clear="pendingClearHistory = false"
        @confirm-clear="clearHistory"
        @restore="restoreHistory"
      />

      <UserAdmin
        v-else-if="nav === 'users'"
        :current-user-id="currentUser.id"
      />

      <aside v-else class="list-panel">
        <PlaceholderPanel
          v-if="nav === 'environments'"
          title="Environments"
          description="环境变量将在阶段 2 提供。当前可直接在 URL 中填写完整地址。"
        />
        <PlaceholderPanel
          v-else
          title="Flows"
          description="流程编排后续提供。"
        />
      </aside>

      <div class="request-column">
        <RequestTabs
          :tabs="openTabs"
          :active-id="activeTabId"
          @select="activateTab"
          @close="closeTab"
          @add="newRequest"
        />
        <RequestWorkspace
          :request="currentTab.request"
          :response="currentTab.response"
          :active-tab="currentTab.configTab"
          :busy="busy"
          @update:request="patchRequest"
          @update:active-tab="patchTab(currentTab.id, { configTab: $event })"
          @update:headers="patchHeaders"
          @update:query="patchQuery"
          @update:urlencoded="patchUrlencoded"
          @update:form-data="patchFormData"
          @url-input="onUrlInput"
          @save="saveCurrent"
          @send="sendRequest"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.boot {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #777;
}

.app-shell {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.topbar {
  height: 48px;
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0 0.85rem;
  background: #fff;
  border-bottom: 1px solid #e5e5e5;
  flex-shrink: 0;
}

.brand {
  font-size: 0.95rem;
}

.ghost {
  padding: 0.3rem 0.7rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.toast {
  color: #b45309;
  font-size: 0.85rem;
}

.user-area {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.username {
  font-size: 0.85rem;
  color: #555;
}

.workspace {
  flex: 1;
  min-height: 0;
  display: flex;
}

.list-panel {
  width: 280px;
  flex-shrink: 0;
  min-height: 0;
  background: #fff;
  border-right: 1px solid #e5e5e5;
}

.request-column {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
</style>
