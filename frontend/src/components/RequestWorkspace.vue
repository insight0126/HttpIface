<script setup>
import { computed, nextTick, ref } from 'vue'
import KeyValueEditor from './KeyValueEditor.vue'

const props = defineProps({
  request: { type: Object, required: true },
  response: { type: Object, default: null },
  activeTab: { type: String, required: true },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits([
  'update:request',
  'update:activeTab',
  'update:headers',
  'update:query',
  'update:urlencoded',
  'update:formData',
  'url-input',
  'save',
  'send',
])

const methods = ['GET', 'POST', 'PUT', 'DELETE', 'PATCH', 'HEAD', 'OPTIONS']
const tabs = [
  { id: 'params', label: 'Params', ready: true },
  { id: 'headers', label: 'Headers', ready: true },
  { id: 'body', label: 'Body', ready: true },
  { id: 'authorization', label: 'Authorization', ready: false },
  { id: 'scripts', label: 'Scripts', ready: false },
  { id: 'docs', label: 'Docs', ready: false },
  { id: 'settings', label: 'Settings', ready: false },
]

const bodyFormatHint = ref('')

const patchRequest = (partial) => {
  emit('update:request', { ...props.request, ...partial })
}

const patchBody = (partial) => {
  emit('update:request', {
    ...props.request,
    body: { ...props.request.body, ...partial },
  })
}

const onRawKeydown = (event) => {
  if (event.key !== 'Tab') return
  event.preventDefault()
  const el = event.target
  const start = el.selectionStart
  const end = el.selectionEnd
  const value = props.request.body.raw || ''
  const indent = '  '
  patchBody({ raw: value.slice(0, start) + indent + value.slice(end) })
  nextTick(() => {
    el.selectionStart = el.selectionEnd = start + indent.length
  })
}

const formatRawBody = () => {
  bodyFormatHint.value = ''
  const raw = props.request.body.raw || ''
  if (!raw.trim()) return
  if (props.request.body.rawLanguage !== 'json') {
    bodyFormatHint.value = '当前仅支持 JSON Beautify'
    return
  }
  try {
    patchBody({ raw: JSON.stringify(JSON.parse(raw), null, 2) })
  } catch {
    bodyFormatHint.value = 'JSON 格式无效，无法 Beautify'
  }
}

const statusClass = computed(() => {
  const code = props.response?.statusCode || 0
  if (!props.response) return ''
  if (props.response.errorMessage) return 'bad'
  if (code >= 200 && code < 300) return 'ok'
  if (code >= 400) return 'bad'
  return 'warn'
})

const headerCount = computed(
  () => (props.request.headers || []).filter((h) => h.key).length,
)
</script>

<template>
  <main class="request-panel" aria-label="请求详情">
    <div class="title-row">
      <input
        class="req-title"
        :value="request.name"
        placeholder="Untitled Request"
        @input="patchRequest({ name: $event.target.value })"
      />
      <button type="button" class="save-btn" :disabled="busy" @click="emit('save')">Save</button>
    </div>

    <div class="url-row">
      <select
        class="method"
        :class="(request.method || '').toLowerCase()"
        :value="request.method"
        @change="patchRequest({ method: $event.target.value })"
      >
        <option v-for="m in methods" :key="m" :value="m">{{ m }}</option>
      </select>
      <input
        class="url"
        :value="request.url"
        placeholder="Enter URL or paste text"
        @input="emit('url-input', $event.target.value)"
      />
      <button type="button" class="send-btn" :disabled="busy" @click="emit('send')">
        {{ busy ? 'Sending…' : 'Send' }}
      </button>
    </div>

    <div class="tabs">
      <button
        v-for="t in tabs"
        :key="t.id"
        type="button"
        :class="{ active: activeTab === t.id }"
        @click="emit('update:activeTab', t.id)"
      >
        {{ t.label }}<template v-if="t.id === 'headers' && headerCount">({{ headerCount }})</template>
      </button>
    </div>

    <div class="config">
      <div v-if="activeTab === 'params'" class="params-panel">
        <h4>Query Params</h4>
        <KeyValueEditor
          :rows="request.query"
          @update:rows="emit('update:query', $event)"
        />
      </div>
      <KeyValueEditor
        v-else-if="activeTab === 'headers'"
        :rows="request.headers"
        @update:rows="emit('update:headers', $event)"
      />
      <div v-else-if="activeTab === 'body'" class="body-panel">
        <div class="body-type">
          <label><input :checked="request.body.type === 'NONE'" type="radio" @change="patchBody({ type: 'NONE' })" /> none</label>
          <label><input :checked="request.body.type === 'RAW'" type="radio" @change="patchBody({ type: 'RAW' })" /> raw</label>
          <label><input :checked="request.body.type === 'URLENCODED'" type="radio" @change="patchBody({ type: 'URLENCODED' })" /> x-www-form-urlencoded</label>
          <label><input :checked="request.body.type === 'FORM_DATA'" type="radio" @change="patchBody({ type: 'FORM_DATA' })" /> form-data</label>
        </div>
        <div v-if="request.body.type === 'RAW'" class="raw">
          <div class="raw-toolbar">
            <select
              :value="request.body.rawLanguage"
              @change="patchBody({ rawLanguage: $event.target.value }); bodyFormatHint = ''"
            >
              <option value="json">JSON</option>
              <option value="text">Text</option>
              <option value="xml">XML</option>
              <option value="html">HTML</option>
              <option value="javascript">JavaScript</option>
            </select>
            <button
              type="button"
              class="beautify-btn"
              :disabled="request.body.rawLanguage !== 'json'"
              @click="formatRawBody"
            >
              Beautify
            </button>
            <span v-if="bodyFormatHint" class="format-hint">{{ bodyFormatHint }}</span>
          </div>
          <textarea
            :value="request.body.raw"
            rows="12"
            spellcheck="false"
            @keydown="onRawKeydown"
            @input="patchBody({ raw: $event.target.value }); bodyFormatHint = ''"
          />
        </div>
        <KeyValueEditor
          v-else-if="request.body.type === 'URLENCODED'"
          :rows="request.body.urlencoded"
          @update:rows="emit('update:urlencoded', $event)"
        />
        <KeyValueEditor
          v-else-if="request.body.type === 'FORM_DATA'"
          :rows="request.body.formData"
          show-type
          @update:rows="emit('update:formData', $event)"
        />
        <p v-else class="muted">该请求无 Body。</p>
      </div>
      <div v-else class="soon">
        <p>{{ tabs.find((t) => t.id === activeTab)?.label }} 将在后续阶段提供。</p>
      </div>
    </div>

    <section class="response">
      <div class="resp-head">
        <h3>Response</h3>
        <div v-if="response" class="resp-meta" :class="statusClass">
          <template v-if="response.errorMessage">错误：{{ response.errorMessage }}</template>
          <template v-else>
            <span>{{ response.statusCode }} {{ response.statusText }}</span>
            <span>{{ response.elapsedMs }} ms</span>
            <span>{{ response.sizeBytes }} B</span>
            <span v-if="response.truncated">（已截断）</span>
          </template>
        </div>
      </div>

      <div v-if="!response" class="resp-empty">
        <div class="rocket" aria-hidden="true">🚀</div>
        <p>点击 <strong>Send</strong> 查看响应</p>
      </div>
      <div v-else-if="response.errorMessage" class="resp-empty">
        <p class="error-text">{{ response.errorMessage }}</p>
      </div>
      <div v-else class="resp-grid">
        <div>
          <h4>Headers</h4>
          <pre>{{ response.headers }}</pre>
        </div>
        <div>
          <h4>Body</h4>
          <pre>{{ response.bodyFormatted || response.body }}</pre>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
.request-panel {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.75rem 1rem 0.35rem;
}

.req-title {
  flex: 1;
  border: none;
  font-size: 1.05rem;
  font-weight: 600;
  padding: 0.25rem 0;
  outline: none;
}

.save-btn {
  padding: 0.35rem 0.85rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.url-row {
  display: grid;
  grid-template-columns: 110px 1fr 100px;
  gap: 0.5rem;
  padding: 0.5rem 1rem 0.75rem;
}

.method,
.url,
.raw select,
.raw textarea,
.beautify-btn {
  border: 1px solid #ddd;
  border-radius: 4px;
  padding: 0.55rem 0.65rem;
  font: inherit;
}

.method.get { color: #007f4e; font-weight: 700; }
.method.post { color: #c97b00; font-weight: 700; }
.method.put { color: #0055aa; font-weight: 700; }
.method.delete { color: #c0392b; font-weight: 700; }
.method.patch { color: #8e44ad; font-weight: 700; }

.send-btn {
  background: #ff6c37;
  border: 1px solid #ff6c37;
  color: #fff;
  border-radius: 4px;
  font-weight: 600;
  cursor: pointer;
}

.send-btn:disabled,
.save-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.tabs {
  display: flex;
  gap: 0.1rem;
  padding: 0 1rem;
  border-bottom: 1px solid #eee;
  overflow-x: auto;
}

.tabs button {
  border: none;
  background: transparent;
  padding: 0.65rem 0.75rem;
  cursor: pointer;
  color: #555;
  white-space: nowrap;
  border-bottom: 2px solid transparent;
}

.tabs button.active {
  color: #ff6c37;
  border-bottom-color: #ff6c37;
  font-weight: 600;
}

.config {
  padding: 0.85rem 1rem;
  border-bottom: 1px solid #eee;
  max-height: 38vh;
  overflow: auto;
}

.params-panel h4 {
  margin: 0 0 0.65rem;
  font-size: 0.9rem;
}

.body-type {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-bottom: 0.75rem;
}

.error-text {
  color: #b91c1c;
  padding: 0 1.5rem;
  text-align: center;
}

.raw {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.raw-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem;
}

.beautify-btn {
  background: #fff;
  cursor: pointer;
  padding: 0.4rem 0.75rem;
}

.beautify-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.format-hint {
  color: #b91c1c;
  font-size: 0.85rem;
}

.raw textarea {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  min-height: 180px;
  tab-size: 2;
  white-space: pre;
  overflow-wrap: normal;
  overflow: auto;
}

.soon,
.muted {
  color: #888;
}

.response {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 0.75rem 1rem 1rem;
}

.resp-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 0.5rem;
}

.resp-head h3 {
  margin: 0;
  font-size: 0.95rem;
}

.resp-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 0.85rem;
  font-size: 0.85rem;
  font-weight: 600;
}

.resp-meta.ok { color: #007f4e; }
.resp-meta.bad { color: #b91c1c; }
.resp-meta.warn { color: #b45309; }

.resp-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #999;
  border: 1px dashed #e5e5e5;
  border-radius: 8px;
  background: #fafafa;
}

.rocket {
  font-size: 2.5rem;
  margin-bottom: 0.5rem;
}

.resp-grid {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1.4fr;
  gap: 0.75rem;
  overflow: hidden;
}

.resp-grid > div {
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.resp-grid h4 {
  flex: none;
  margin: 0 0 0.35rem;
  font-size: 0.85rem;
}

.resp-grid pre {
  flex: 1;
  min-height: 0;
  margin: 0;
  overflow: auto;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  word-break: break-word;
  background: #f8f8f8;
  border: 1px solid #eee;
  border-radius: 6px;
  padding: 0.65rem;
  font-size: 0.8rem;
}

@media (max-width: 960px) {
  .url-row,
  .resp-grid {
    grid-template-columns: 1fr;
  }
}
</style>
