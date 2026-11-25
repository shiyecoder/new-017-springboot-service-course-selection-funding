<template>
  <div class="login">
    <div class="panel">
      <!-- 左侧品牌区：背景图为课后服务课堂实拍，加深色遮罩保证文字可读 -->
      <div class="brand-side">
        <div class="bg"></div>
        <div class="brand-inner">
          <div class="logo">
            <span class="mark">课</span>
            <span class="name">课后服务选课与经费管理</span>
          </div>
          <h1>让每一门课后服务课<br />都开得清、算得明</h1>
          <p>
            课程发布 · 家长选课 · 名额与冲突校验 · 教师点名 · 课时结算 · 政策减免，一个系统跑完整个学期。
          </p>
          <div class="stats">
            <div><b class="nums">24</b><span>本学期开课</span></div>
            <div><b class="nums">729</b><span>选课人次</span></div>
            <div><b class="nums">5,375</b><span>点名记录</span></div>
          </div>
        </div>
      </div>

      <!-- 右侧登录表单 -->
      <div class="form-side">
        <h2>账号登录</h2>
        <p class="sub">教务管理员、任课教师、家长使用同一入口，登录后进入对应端</p>

        <div class="form">
          <div class="field">
            <label>账号</label>
            <el-input v-model="form.username" placeholder="请输入账号" size="large" @keyup.enter="submit" />
          </div>
          <div class="field">
            <label>密码</label>
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              size="large"
              @keyup.enter="submit"
            />
          </div>
          <div class="row">
            <el-checkbox v-model="remember">记住账号</el-checkbox>
            <span class="tip">忘记密码请联系教务处重置</span>
          </div>
          <el-button type="primary" class="submit" :loading="loading" @click="submit">登 录</el-button>
        </div>

        <div class="demo">
          <div class="demo-title">演示账号</div>
          <div class="demo-row" v-for="acc in accounts" :key="acc.username" @click="fill(acc)">
            <span class="pill" :class="acc.type">{{ acc.role }}</span>
            <span class="nums">{{ acc.username }} / {{ acc.password }}</span>
            <span class="use">点此填入</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import { roleHome, setLogin, setMenus } from '../store/user'

const router = useRouter()
const loading = ref(false)
const remember = ref(true)
const form = reactive({ username: '', password: '' })

const accounts = [
  { role: '教务管理员', username: 'admin', password: 'admin123', type: 'brand' },
  { role: '教务员', username: 'jm01', password: '123456', type: 'brand' },
  { role: '任课教师', username: 'teacher01', password: '123456', type: 'info' },
  { role: '家长', username: 'parent01', password: '123456', type: 'warning' }
]

function fill(acc) {
  form.username = acc.username
  form.password = acc.password
}

onMounted(() => {
  const saved = localStorage.getItem('as_last_user')
  if (saved) {
    form.username = saved
  }
})

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const data = await api.login({ username: form.username.trim(), password: form.password })
    setLogin(data)
    if (remember.value) {
      localStorage.setItem('as_last_user', form.username.trim())
    }
    try {
      setMenus(await api.menus())
    } catch (e) {
      setMenus([])
    }
    ElMessage.success(`欢迎回来，${data.userInfo.realName || data.userInfo.username}`)
    router.replace(roleHome(data.userInfo.roleCode))
  } catch (e) {
    // 具体错误信息已由请求拦截器提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: #f6f3ec;
  padding: 24px;
}
.panel {
  width: 1040px;
  max-width: 100%;
  min-height: 588px;
  background: #fff;
  border-radius: 18px;
  box-shadow: 0 24px 64px rgba(22, 33, 30, 0.12);
  display: flex;
  overflow: hidden;
}
.brand-side {
  flex: 1.05;
  position: relative;
  color: #fff;
  padding: 38px 40px;
  display: flex;
  overflow: hidden;
}
.bg {
  position: absolute;
  inset: 0;
  background: url('../assets/login-bg.jpg') center/cover no-repeat;
  filter: saturate(0.9);
}
.brand-side::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(150deg, rgba(20, 55, 47, 0.92), rgba(36, 95, 81, 0.86) 55%, rgba(46, 125, 107, 0.72));
}
.brand-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
}
.logo {
  display: flex;
  align-items: center;
  gap: 11px;
  font-size: 16px;
  font-weight: 600;
}
.logo .mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #f2a03d, #e07b24);
  display: grid;
  place-items: center;
  font-weight: 700;
  color: #fff;
}
.brand-side h1 {
  font-size: 29px;
  line-height: 1.45;
  margin: 52px 0 0;
  font-weight: 600;
  letter-spacing: 0.5px;
}
.brand-side p {
  font-size: 13px;
  line-height: 2;
  opacity: 0.82;
  margin: 14px 0 0;
  max-width: 340px;
}
.stats {
  display: flex;
  gap: 34px;
  margin-top: auto;
}
.stats b {
  font-size: 22px;
  display: block;
}
.stats span {
  font-size: 12px;
  opacity: 0.75;
}
.form-side {
  flex: 1;
  padding: 46px 48px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.form-side h2 {
  margin: 0;
  font-size: 21px;
  color: var(--t1);
  font-weight: 600;
}
.form-side .sub {
  margin: 8px 0 26px;
  font-size: 13px;
  color: var(--t3);
  line-height: 1.7;
}
.field {
  margin-bottom: 16px;
}
.field label {
  display: block;
  font-size: 12px;
  color: var(--t3);
  margin-bottom: 7px;
}
.field :deep(.el-input__wrapper) {
  height: 44px;
  border-radius: 8px;
}
.row {
  display: flex;
  align-items: center;
  margin: 2px 0 20px;
  font-size: 13px;
}
.row .tip {
  margin-left: auto;
  color: var(--t3);
  font-size: 12px;
}
.submit {
  width: 100%;
  height: 44px;
  font-size: 15px;
  letter-spacing: 2px;
}
.demo {
  margin-top: 22px;
  background: #f7faf8;
  border-radius: 8px;
  padding: 10px 12px;
}
.demo-title {
  font-size: 12px;
  color: var(--t3);
  margin-bottom: 6px;
}
.demo-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--t3);
  padding: 3px 0;
  cursor: pointer;
}
.demo-row:hover {
  color: var(--brand);
}
.demo-row .use {
  margin-left: auto;
  color: var(--brand);
  opacity: 0;
}
.demo-row:hover .use {
  opacity: 1;
}
@media (max-width: 900px) {
  .brand-side {
    display: none;
  }
}
</style>
