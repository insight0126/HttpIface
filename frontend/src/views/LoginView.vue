<script setup>
import { ref } from 'vue'
import { api } from '../api'

const emit = defineEmits(['logged-in'])

const username = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)

const submit = async () => {
  error.value = ''
  if (!username.value.trim() || !password.value) {
    error.value = '请输入用户名和密码'
    return
  }
  try {
    busy.value = true
    const user = await api.login(username.value, password.value)
    password.value = ''
    emit('logged-in', user)
  } catch (e) {
    error.value = e.message || '用户名或密码错误'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <form class="card" @submit.prevent="submit">
      <h1>HttpIface</h1>
      <p class="sub">接口测试（需登录）</p>
      <label>
        用户名
        <input v-model="username" name="username" autocomplete="username" autofocus />
      </label>
      <label>
        密码
        <input
          v-model="password"
          type="password"
          name="password"
          autocomplete="current-password"
          @keyup.enter="submit"
        />
      </label>
      <button type="submit" class="primary" :disabled="busy">
        {{ busy ? '登录中…' : '登录' }}
      </button>
      <p v-if="error" class="error">{{ error }}</p>
    </form>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f5f5;
}

.card {
  width: 360px;
  padding: 2rem 1.75rem 1.6rem;
  background: #fff;
  border: 1px solid #e5e5e5;
  border-radius: 10px;
  box-shadow: 0 8px 24px rgb(0 0 0 / 6%);
}

h1 {
  margin: 0;
  text-align: center;
  font-size: 1.35rem;
}

.sub {
  margin: 0.35rem 0 1.4rem;
  text-align: center;
  color: #777;
  font-size: 0.9rem;
}

label {
  display: block;
  margin-bottom: 0.85rem;
  font-size: 0.85rem;
  color: #444;
}

input {
  display: block;
  width: 100%;
  margin-top: 0.3rem;
  padding: 0.5rem 0.6rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  font: inherit;
}

.primary {
  width: 100%;
  margin-top: 0.35rem;
  padding: 0.55rem;
  border: none;
  border-radius: 4px;
  background: #ff6c37;
  color: #fff;
  cursor: pointer;
}

.error {
  margin: 0.75rem 0 0;
  color: #b91c1c;
  font-size: 0.85rem;
  text-align: center;
}
</style>
