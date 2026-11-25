<template>
  <div>
    <div class="page-head">
      <div>
        <h1>个人信息</h1>
        <p>维护本人的姓名、手机号与头像；修改密码后当前登录不会中断，下次登录请使用新密码</p>
      </div>
    </div>

    <div class="grid">
      <div class="card">
        <div class="side">
          <el-avatar :size="86" :src="profile.avatar || ''" class="ava">{{ initial }}</el-avatar>
          <div class="name">{{ profile.realName || profile.username }}</div>
          <span class="pill" :class="ROLE_LABEL[profile.roleCode]?.type">{{ ROLE_LABEL[profile.roleCode]?.text || profile.roleCode }}</span>
          <div class="meta">
            <div><span>登录账号</span><b>{{ dash(profile.username) }}</b></div>
            <div><span>手机号</span><b>{{ dash(profile.phone) }}</b></div>
            <div><span>最后登录</span><b>{{ formatDateTime(profile.lastLoginAt) }}</b></div>
          </div>
        </div>
      </div>

      <div class="card">
        <el-tabs v-model="tab">
          <el-tab-pane label="基本资料" name="info">
            <el-form :model="form" label-width="90px" style="max-width: 460px; padding-top: 6px">
              <el-form-item label="头像">
                <ImageUpload v-model="form.avatar" biz-type="avatar" tip="建议 1:1 正方形，不超过 2MB" />
              </el-form-item>
              <el-form-item label="姓名">
                <el-input v-model="form.realName" placeholder="真实姓名" />
              </el-form-item>
              <el-form-item label="手机号">
                <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="saving" @click="saveInfo">保存修改</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <el-tab-pane label="修改密码" name="pwd">
            <el-form :model="pwd" label-width="90px" style="max-width: 460px; padding-top: 6px">
              <el-form-item label="当前密码">
                <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入当前密码" />
              </el-form-item>
              <el-form-item label="新密码">
                <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
              </el-form-item>
              <el-form-item label="确认新密码">
                <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="pwdSaving" @click="savePwd">确认修改</el-button>
              </el-form-item>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import ImageUpload from '../components/ImageUpload.vue'
import { clearAuth, setUser } from '../store/user'
import { ROLE_LABEL, dash, formatDateTime } from '../utils/format'

const router = useRouter()
const tab = ref('info')
const saving = ref(false)
const pwdSaving = ref(false)
const profile = ref({})
const form = reactive({ realName: '', phone: '', avatar: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const initial = computed(() => (profile.value.realName || profile.value.username || 'U').slice(0, 1))

async function load() {
  const data = await api.profile()
  profile.value = data
  Object.assign(form, { realName: data.realName || '', phone: data.phone || '', avatar: data.avatar || '' })
}

async function saveInfo() {
  if (!form.realName) return ElMessage.warning('请填写姓名')
  saving.value = true
  try {
    const data = await api.updateProfile({ ...form })
    profile.value = { ...profile.value, ...data }
    setUser(data)
    ElMessage.success('资料已更新')
  } finally {
    saving.value = false
  }
}

async function savePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) return ElMessage.warning('请填写当前密码与新密码')
  if (pwd.newPassword.length < 6) return ElMessage.warning('新密码至少 6 位')
  if (pwd.newPassword !== pwd.confirm) return ElMessage.warning('两次输入的新密码不一致')
  pwdSaving.value = true
  try {
    await api.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已修改，请重新登录')
    clearAuth()
    router.replace('/login')
  } finally {
    pwdSaving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: 320px 1fr;
  gap: 16px;
  align-items: start;
}
.side {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 26px 12px 10px;
}
.ava {
  background: var(--brand);
  color: #fff;
  font-size: 30px;
}
.name {
  font-size: 16px;
  font-weight: 600;
  color: var(--t1);
}
.meta {
  width: 100%;
  margin-top: 14px;
  border-top: 1px solid var(--line);
  padding-top: 14px;
  font-size: 13px;
}
.meta div {
  display: flex;
  justify-content: space-between;
  padding: 6px 4px;
}
.meta span {
  color: var(--t3);
}
.meta b {
  color: var(--t1);
  font-weight: 500;
}
</style>
