<script setup>
import { ref } from 'vue'
import { api } from '../api'

const props = defineProps({
  forced: { type: Boolean, default: false },
})

const emit = defineEmits(['saved', 'cancel'])

const oldPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const error = ref('')
const busy = ref(false)

const submit = async () => {
  error.value = ''
  if (!oldPassword.value || !newPassword.value) {
    error.value = '请填写原密码和新密码'
    return
  }
  if (newPassword.value.length < 8) {
    error.value = '新密码长度至少 8 位'
    return
  }
  if (newPassword.value === oldPassword.value) {
    error.value = '新密码不能与原密码相同'
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    error.value = '两次输入的新密码不一致'
    return
  }
  try {
    busy.value = true
    const user = await api.changePassword(oldPassword.value, newPassword.value)
    oldPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
    emit('saved', user)
  } catch (e) {
    error.value = e.message || '修改失败'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="bar" :class="{ forced }">
    <strong>{{ forced ? '首次登录请修改密码' : '修改密码' }}</strong>
    <input v-model="oldPassword" type="password" placeholder="原密码" autocomplete="current-password" />
    <input v-model="newPassword" type="password" placeholder="新密码（至少 8 位）" autocomplete="new-password" />
    <input
      v-model="confirmPassword"
      type="password"
      placeholder="确认新密码"
      autocomplete="new-password"
      @keyup.enter="submit"
    />
    <button type="button" class="primary" :disabled="busy" @click="submit">保存</button>
    <button v-if="!forced" type="button" :disabled="busy" @click="emit('cancel')">取消</button>
    <span v-if="error" class="error">{{ error }}</span>
  </div>
</template>

<style scoped>
.bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.5rem;
  padding: 0.55rem 0.85rem;
  background: #fff8f5;
  border-bottom: 1px solid #f0d6cc;
}

.bar.forced {
  background: #fff1eb;
}

strong {
  font-size: 0.85rem;
}

input {
  width: 160px;
  padding: 0.35rem 0.5rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  font: inherit;
}

button {
  padding: 0.3rem 0.7rem;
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

.error {
  color: #b91c1c;
  font-size: 0.85rem;
}
</style>
