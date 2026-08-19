<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const props = defineProps({
  currentUserId: { type: [Number, String], default: null },
})

const users = ref([])
const error = ref('')
const busy = ref(false)
const showCreate = ref(false)
const createForm = ref({ username: '', password: '', displayName: '', role: 'USER' })
const pendingToggle = ref(null)
const resetTarget = ref(null)
const resetPassword = ref('')

const load = async () => {
  users.value = await api.listUsers()
}

const notify = (text) => {
  error.value = text
}

onMounted(async () => {
  try {
    await load()
  } catch (e) {
    notify(e.message)
  }
})

const createUser = async () => {
  const { username, password, displayName, role } = createForm.value
  if (!username.trim() || !password) {
    notify('请输入用户名和初始密码')
    return
  }
  try {
    busy.value = true
    await api.createUser({ username, password, displayName, role })
    createForm.value = { username: '', password: '', displayName: '', role: 'USER' }
    showCreate.value = false
    await load()
    notify('已创建用户')
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const confirmToggle = async () => {
  const target = pendingToggle.value
  if (!target) return
  try {
    busy.value = true
    await api.patchUser(target.id, { enabled: !target.enabled })
    pendingToggle.value = null
    await load()
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const confirmReset = async () => {
  const target = resetTarget.value
  if (!target) return
  if (!resetPassword.value) {
    notify('请输入新密码')
    return
  }
  try {
    busy.value = true
    await api.patchUser(target.id, { password: resetPassword.value })
    resetTarget.value = null
    resetPassword.value = ''
    await load()
    notify('已重置密码，对方下次登录需修改')
  } catch (e) {
    notify(e.message)
  } finally {
    busy.value = false
  }
}

const formatTime = (value) => {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}
</script>

<template>
  <aside class="list-panel" aria-label="用户管理">
    <div class="list-head">
      <strong>Users</strong>
      <button type="button" class="icon-btn" title="新建用户" @click="showCreate = true; pendingToggle = null; resetTarget = null">+</button>
    </div>

    <p v-if="error" class="hint">{{ error }}</p>

    <div v-if="showCreate" class="inline-form">
      <input v-model="createForm.username" placeholder="用户名" maxlength="64" />
      <input v-model="createForm.displayName" placeholder="显示名（可选）" maxlength="100" />
      <input v-model="createForm.password" type="password" placeholder="初始密码（至少 8 位）" />
      <select v-model="createForm.role">
        <option value="USER">USER</option>
        <option value="ADMIN">ADMIN</option>
      </select>
      <div class="inline-actions">
        <button type="button" class="primary" :disabled="busy" @click="createUser">创建</button>
        <button type="button" :disabled="busy" @click="showCreate = false">取消</button>
      </div>
    </div>

    <div v-if="pendingToggle" class="confirm-bar">
      <span>{{ pendingToggle.enabled ? '确认禁用该账号？' : '确认启用该账号？' }}</span>
      <div class="inline-actions">
        <button type="button" class="danger" :disabled="busy" @click="confirmToggle">确定</button>
        <button type="button" :disabled="busy" @click="pendingToggle = null">取消</button>
      </div>
    </div>

    <div v-else-if="resetTarget" class="inline-form">
      <span>重置 {{ resetTarget.username }} 的密码</span>
      <input v-model="resetPassword" type="password" placeholder="新密码（至少 8 位）" @keyup.enter="confirmReset" />
      <div class="inline-actions">
        <button type="button" class="primary" :disabled="busy" @click="confirmReset">重置</button>
        <button type="button" :disabled="busy" @click="resetTarget = null; resetPassword = ''">取消</button>
      </div>
    </div>

    <ul>
      <li v-for="user in users" :key="user.id">
        <div class="row">
          <strong>{{ user.username }}</strong>
          <em>{{ user.role }}</em>
        </div>
        <div class="meta">
          {{ user.displayName || '—' }} · {{ user.enabled ? '启用' : '禁用' }} · {{ formatTime(user.createdAt) }}
        </div>
        <div class="actions">
          <button
            v-if="user.id !== currentUserId"
            type="button"
            class="link"
            :disabled="busy"
            @click="pendingToggle = user; resetTarget = null; showCreate = false"
          >
            {{ user.enabled ? '禁用' : '启用' }}
          </button>
          <button
            type="button"
            class="link"
            :disabled="busy"
            @click="resetTarget = user; pendingToggle = null; showCreate = false; resetPassword = ''"
          >
            重置密码
          </button>
        </div>
      </li>
    </ul>
  </aside>
</template>

<style scoped>
.list-panel {
  width: 280px;
  flex-shrink: 0;
  min-height: 0;
  overflow: auto;
  background: #fff;
  border-right: 1px solid #e5e5e5;
}

.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.7rem 0.75rem 0.35rem;
}

.icon-btn {
  width: 26px;
  height: 26px;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.hint {
  margin: 0 0.75rem 0.4rem;
  color: #b45309;
  font-size: 0.8rem;
}

ul {
  list-style: none;
  margin: 0;
  padding: 0 0 1rem;
}

li {
  padding: 0.55rem 0.75rem;
  border-top: 1px solid #f0f0f0;
}

.row {
  display: flex;
  justify-content: space-between;
  gap: 0.5rem;
}

em {
  font-style: normal;
  font-size: 0.75rem;
  color: #ff6c37;
}

.meta,
.actions {
  margin-top: 0.25rem;
  font-size: 0.78rem;
  color: #666;
}

.actions {
  display: flex;
  gap: 0.6rem;
}

.link {
  border: none;
  background: transparent;
  color: #b91c1c;
  cursor: pointer;
  padding: 0;
  font: inherit;
}

.inline-form,
.confirm-bar {
  margin: 0.5rem 0.65rem;
  padding: 0.55rem;
  border: 1px solid #e5e5e5;
  border-radius: 6px;
  background: #fafafa;
}

.inline-form input,
.inline-form select {
  display: block;
  width: 100%;
  margin-top: 0.35rem;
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

.primary {
  background: #ff6c37;
  border-color: #ff6c37;
  color: #fff;
}

.danger {
  background: #b91c1c;
  border-color: #b91c1c;
  color: #fff;
}

.confirm-bar span,
.inline-form span {
  display: block;
  font-size: 0.85rem;
  color: #444;
}
</style>
