<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { AUTH_EXPIRED, api, cloneRequest, emptyRequest } from './api'
import NavRail from './components/NavRail.vue'
import CollectionList from './components/CollectionList.vue'
import FileMenu from './components/FileMenu.vue'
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
  folderId = null,
  historyId = null,
  request = emptyRequest(),
  response = null,
  configTab = 'params',
  dirty = false,
} = {}) => ({
  id: nextTabId(),
  requestId,
  collectionId,
  folderId,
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
const foldersByCollection = reactive({})
const expandedIds = reactive({})
const expandedFolderIds = reactive({})
const history = ref([])
const selectedCollectionId = ref(null)
const selectedFolderId = ref(null)
const openTabs = ref([createTab()])
const activeTabId = ref(openTabs.value[0].id)
const busy = ref(false)
const message = ref('')
const syncingFromUrl = ref(false)
const showNewCollection = ref(false)
const newCollectionName = ref('')
const newFolderCollectionId = ref(null)
const newFolderName = ref('')
const pendingDeleteCollectionId = ref(null)
const pendingDeleteFolderId = ref(null)
const pendingDeleteRequestId = ref(null)
const pendingClearHistory = ref(false)
const copiedRequest = ref(null)
const authReady = ref(false)
const currentUser = ref(null)
const showPasswordForm = ref(false)

const currentTab = computed(
  () => openTabs.value.find((t) => t.id === activeTabId.value) || openTabs.value[0],
)
const currentRequestId = computed(() => currentTab.value?.requestId ?? null)
const hasCopiedRequest = computed(() => !!copiedRequest.value)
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
  selectedFolderId.value = tab.folderId ?? null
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

const closeAllTabs = () => {
  const blank = createTab({
    collectionId: selectedCollectionId.value,
    folderId: selectedFolderId.value,
  })
  openTabs.value = [blank]
  activateTab(blank.id)
}

const closeOtherTabs = (id) => {
  const keep = openTabs.value.find((t) => t.id === id)
  if (!keep) return
  openTabs.value = [keep]
  activateTab(keep.id)
}

const closeTabsToRight = (id) => {
  const idx = openTabs.value.findIndex((t) => t.id === id)
  if (idx < 0 || idx >= openTabs.value.length - 1) return
  const kept = openTabs.value.slice(0, idx + 1)
  openTabs.value = kept
  if (!kept.some((t) => t.id === activeTabId.value)) {
    activateTab(kept[kept.length - 1].id)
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
  const [requests, folders] = await Promise.all([
    api.listRequests(id),
    api.listFolders(id),
  ])
  requestsByCollection[id] = requests
  foldersByCollection[id] = folders
  return requests
}

const toggleExpand = async (id) => {
  selectedCollectionId.value = id
  selectedFolderId.value = null
  const next = !expandedIds[id]
  expandedIds[id] = next
  if (next && (!requestsByCollection[id] || !foldersByCollection[id])) {
    try {
      await loadCollectionRequests(id)
    } catch (e) {
      notify(e.message)
    }
  }
}

const toggleFolder = (folderId) => {
  expandedFolderIds[folderId] = !expandedFolderIds[folderId]
}

const selectFolder = ({ collectionId, folderId }) => {
  selectedCollectionId.value = collectionId
  selectedFolderId.value = folderId
  expandedFolderIds[folderId] = true
}

const newRequest = (target = null) => {
  const collectionId =
    target && typeof target === 'object' && target.collectionId != null
      ? target.collectionId
      : selectedCollectionId.value
  const folderId =
    target && typeof target === 'object' && 'folderId' in target
      ? target.folderId ?? null
      : selectedFolderId.value
  if (collectionId != null) {
    selectedCollectionId.value = collectionId
    selectedFolderId.value = folderId
    expandedIds[collectionId] = true
    if (folderId != null) {
      expandedFolderIds[folderId] = true
    }
  }
  addTab(
    createTab({
      collectionId,
      folderId,
    }),
  )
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
    selectedFolderId.value = detail.folderId ?? null
    if (detail.folderId) {
      expandedFolderIds[detail.folderId] = true
    }
    addTab(
      createTab({
        requestId: detail.id,
        collectionId: detail.collectionId,
        folderId: detail.folderId ?? null,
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
  newFolderCollectionId.value = null
  pendingDeleteCollectionId.value = null
  pendingDeleteFolderId.value = null
  pendingDeleteRequestId.value = null
}

const openCreateFolder = async (collectionId) => {
  newFolderCollectionId.value = collectionId
  newFolderName.value = ''
  showNewCollection.value = false
  pendingDeleteCollectionId.value = null
  pendingDeleteFolderId.value = null
  pendingDeleteRequestId.value = null
  selectedCollectionId.value = collectionId
  expandedIds[collectionId] = true
  if (!requestsByCollection[collectionId] || !foldersByCollection[collectionId]) {
    try {
      await loadCollectionRequests(collectionId)
    } catch (e) {
      notify(e.message)
    }
  }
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
    selectedFolderId.value = null
    requestsByCollection[created.id] = []
    foldersByCollection[created.id] = []
    notify(`已创建集合：${created.name}`)
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const downloadJson = (fileName, data) => {
  const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName || 'collection.postman_collection.json'
  a.rel = 'noopener'
  a.style.display = 'none'
  document.body.appendChild(a)
  a.click()
  a.remove()
  // 延迟释放，避免部分浏览器下载未开始就失效
  setTimeout(() => URL.revokeObjectURL(url), 1500)
}

const resolveExportCollectionId = () => {
  if (selectedCollectionId.value != null) return selectedCollectionId.value
  const tabCid = currentTab.value?.collectionId
  if (tabCid != null) return tabCid
  const expanded = collections.value.find((c) => expandedIds[c.id])
  if (expanded) return expanded.id
  return collections.value[0]?.id ?? null
}

const importCollectionFile = async (file) => {
  try {
    busy.value = true
    const content = await file.text()
    const result = await api.importCollection({
      format: 'auto',
      content,
      fileName: file.name,
    })
    await refreshCollections()
    const id = result.collectionId
    expandedIds[id] = true
    selectedCollectionId.value = id
    selectedFolderId.value = null
    await loadCollectionRequests(id)
    nav.value = 'collections'
    const warn =
      result.warnings?.length > 0 ? `（${result.warnings.length} 条警告）` : ''
    notify(
      `已导入「${result.collectionName}」：${result.requestCount} 个请求` +
        (result.folderCount ? `，${result.folderCount} 个文件夹` : '') +
        warn,
    )
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const exportSelectedCollection = async () => {
  const collectionId = resolveExportCollectionId()
  if (collectionId == null) {
    notify('没有可导出的集合，请先创建或导入一个集合')
    return
  }
  try {
    busy.value = true
    selectedCollectionId.value = collectionId
    const { fileName, json } = await api.exportCollection(collectionId)
    downloadJson(fileName, json)
    notify(`已导出：${fileName}`)
  } catch (e) {
    notify(e.message || '导出失败')
  } finally {
    busy.value = false
  }
}

const createFolder = async () => {
  const collectionId = newFolderCollectionId.value
  const name = newFolderName.value.trim()
  if (!collectionId) return
  if (!name) {
    notify('请输入文件夹名称')
    return
  }
  try {
    busy.value = true
    const created = await api.createFolder(collectionId, name)
    newFolderCollectionId.value = null
    newFolderName.value = ''
    await loadCollectionRequests(collectionId)
    expandedIds[collectionId] = true
    expandedFolderIds[created.id] = true
    selectedCollectionId.value = collectionId
    selectedFolderId.value = created.id
    notify(`已创建文件夹：${created.name}`)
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
    delete foldersByCollection[id]
    if (selectedCollectionId.value === id) {
      selectedCollectionId.value = null
      selectedFolderId.value = null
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

const confirmDeleteFolder = async () => {
  const folderId = pendingDeleteFolderId.value
  if (folderId == null) return
  let collectionId = selectedCollectionId.value
  for (const [cid, list] of Object.entries(foldersByCollection)) {
    if ((list || []).some((f) => f.id === folderId)) {
      collectionId = Number(cid)
      break
    }
  }
  try {
    busy.value = true
    await api.deleteFolder(folderId)
    pendingDeleteFolderId.value = null
    delete expandedFolderIds[folderId]
    if (selectedFolderId.value === folderId) {
      selectedFolderId.value = null
    }
    openTabs.value = openTabs.value.map((tab) =>
      tab.folderId === folderId ? { ...tab, folderId: null } : tab,
    )
    if (collectionId) {
      await loadCollectionRequests(collectionId)
    }
    notify('文件夹已删除，请求已移到集合根下')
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

const copyName = (name) => {
  const base = (name || 'Untitled Request').trim() || 'Untitled Request'
  return / copy$/i.test(base) ? `${base} 2` : `${base} Copy`
}

const isTypingTarget = (target) => {
  if (!(target instanceof Element)) return false
  const tag = target.tagName
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return true
  if (target.isContentEditable) return true
  return !!target.closest('input, textarea, select, [contenteditable="true"]')
}

const copyRequest = async (item) => {
  try {
    busy.value = true
    const detail = await api.getRequest(item.id)
    const cloned = cloneRequest({
      ...detail.request,
      name: detail.name || detail.request?.name,
    })
    copiedRequest.value = cloned
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const copyFocusedRequest = async () => {
  if (busy.value) return
  const id = currentRequestId.value
  if (id != null) {
    await copyRequest({ id })
    return
  }
  const tab = currentTab.value
  if (!tab?.request) {
    notify('请先选中一个请求再 Ctrl+C 复制')
    return
  }
  const cloned = cloneRequest(tab.request)
  copiedRequest.value = cloned
}

const pasteRequest = async (target) => {
  const collectionId = typeof target === 'object' ? target.collectionId : target
  const folderId = typeof target === 'object' ? target.folderId ?? null : null
  if (!copiedRequest.value) {
    notify('请先 Ctrl+C 或右键复制请求')
    return
  }
  if (!collectionId) {
    notify('请先选中集合或文件夹再粘贴')
    return
  }
  try {
    busy.value = true
    const payload = cloneRequest({
      ...copiedRequest.value,
      name: copyName(copiedRequest.value.name),
    })
    const saved = await api.saveRequest(collectionId, payload, null, folderId)
    expandedIds[collectionId] = true
    selectedCollectionId.value = collectionId
    selectedFolderId.value = folderId
    if (folderId) {
      expandedFolderIds[folderId] = true
    }
    await loadCollectionRequests(collectionId)
    const detail = await api.getRequest(saved.id)
    addTab(
      createTab({
        requestId: detail.id,
        collectionId: detail.collectionId,
        folderId: detail.folderId ?? folderId,
        request: detail.request,
      }),
    )
    notify(`已粘贴：${payload.name}`)
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const pasteFocusedTarget = async () => {
  if (busy.value) return
  if (!selectedCollectionId.value) {
    notify('请先选中集合或文件夹再 Ctrl+V 粘贴')
    return
  }
  await pasteRequest({
    collectionId: selectedCollectionId.value,
    folderId: selectedFolderId.value,
  })
}

const onCollectionShortcut = (event) => {
  if (!currentUser.value || mustChangePassword.value) return
  if (nav.value !== 'collections') return
  if (!(event.ctrlKey || event.metaKey) || event.altKey) return
  if (isTypingTarget(event.target)) return
  const key = event.key.toLowerCase()
  if (key === 'c') {
    event.preventDefault()
    copyFocusedRequest()
  } else if (key === 'v') {
    event.preventDefault()
    pasteFocusedTarget()
  }
}

const moveRequest = async ({ request, collectionId, folderId, sourceCollectionId = null }) => {
  if (!request?.id || !collectionId) return
  try {
    busy.value = true
    const detail = await api.getRequest(request.id)
    const fromCollectionId = sourceCollectionId ?? detail.collectionId
    const payload = cloneRequest({
      ...detail.request,
      name: detail.name || detail.request?.name,
    })
    const saved = await api.saveRequest(collectionId, payload, request.id, folderId)
    openTabs.value = openTabs.value.map((tab) =>
      tab.requestId === request.id
        ? { ...tab, folderId: saved.folderId ?? folderId ?? null, collectionId }
        : tab,
    )
    selectedCollectionId.value = collectionId
    selectedFolderId.value = folderId ?? null
    if (folderId) {
      expandedFolderIds[folderId] = true
    }
    expandedIds[collectionId] = true
    await loadCollectionRequests(collectionId)
    if (fromCollectionId && Number(fromCollectionId) !== Number(collectionId)) {
      await loadCollectionRequests(fromCollectionId)
    }
    const cross = fromCollectionId && Number(fromCollectionId) !== Number(collectionId)
    notify(
      cross
        ? folderId
          ? '已拖拽到目标集合的文件夹'
          : '已拖拽到目标集合'
        : folderId
          ? '已移入文件夹'
          : '已移到集合根下',
    )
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
  const folderId = tab.folderId !== undefined ? tab.folderId : selectedFolderId.value
  try {
    busy.value = true
    const saved = await api.saveRequest(collectionId, tab.request, tab.requestId, folderId)
    patchTab(tab.id, {
      requestId: saved.id,
      collectionId,
      folderId: saved.folderId ?? folderId ?? null,
      dirty: false,
    })
    selectedCollectionId.value = collectionId
    if (saved.folderId != null) {
      selectedFolderId.value = saved.folderId
    }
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
  window.addEventListener('keydown', onCollectionShortcut)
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
  window.removeEventListener('keydown', onCollectionShortcut)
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
      <FileMenu
        v-if="!mustChangePassword"
        :busy="busy"
        @import-file="importCollectionFile"
        @export="exportSelectedCollection"
      />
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
        :folders-by-collection="foldersByCollection"
        :expanded-ids="expandedIds"
        :expanded-folder-ids="expandedFolderIds"
        :selected-collection-id="selectedCollectionId"
        :selected-folder-id="selectedFolderId"
        :current-request-id="currentRequestId"
        :show-new-collection="showNewCollection"
        :new-collection-name="newCollectionName"
        :new-folder-collection-id="newFolderCollectionId"
        :new-folder-name="newFolderName"
        :pending-delete-collection-id="pendingDeleteCollectionId"
        :pending-delete-folder-id="pendingDeleteFolderId"
        :pending-delete-request-id="pendingDeleteRequestId"
        :has-copied-request="hasCopiedRequest"
        :busy="busy"
        @update:new-collection-name="newCollectionName = $event"
        @update:new-folder-name="newFolderName = $event"
        @open-create="openCreateCollection"
        @cancel-create="showNewCollection = false"
        @create="createCollection"
        @open-create-folder="openCreateFolder"
        @cancel-create-folder="newFolderCollectionId = null; newFolderName = ''"
        @create-folder="createFolder"
        @toggle-expand="toggleExpand"
        @toggle-folder="toggleFolder"
        @select-folder="selectFolder"
        @select-request="loadRequest"
        @new-request="newRequest"
        @copy-request="copyRequest"
        @paste-request="pasteRequest"
        @move-request="moveRequest"
        @ask-delete="pendingDeleteCollectionId = $event; pendingDeleteFolderId = null; pendingDeleteRequestId = null"
        @cancel-delete="pendingDeleteCollectionId = null"
        @confirm-delete="confirmDeleteCollection"
        @ask-delete-folder="pendingDeleteFolderId = $event; pendingDeleteCollectionId = null; pendingDeleteRequestId = null"
        @cancel-delete-folder="pendingDeleteFolderId = null"
        @confirm-delete-folder="confirmDeleteFolder"
        @ask-delete-request="pendingDeleteRequestId = $event; pendingDeleteCollectionId = null; pendingDeleteFolderId = null"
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
          @close-all="closeAllTabs"
          @close-others="closeOtherTabs"
          @close-right="closeTabsToRight"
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
