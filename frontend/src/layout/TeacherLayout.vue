<template>
  <div class="shell">
    <aside class="side">
      <div class="logo">
        <span class="mark">课</span>
        <span class="name">教师工作台<small>TEACHER DESK</small></span>
      </div>
      <nav class="nav">
        <div v-for="m in menus" :key="m.id" class="item" :class="{ on: isActive(m.path) }">
          <router-link :to="m.path">
            <el-icon class="ic"><component :is="iconOf(m.icon)" /></el-icon>
            <span>{{ m.name }}</span>
          </router-link>
        </div>
      </nav>
      <div class="side-foot">
        <div class="t">本学期</div>
        <div class="v nums">{{ stat.courseCount || 0 }} 门课 · {{ stat.confirmedLessons || 0 }} 课时</div>
      </div>
    </aside>

    <div class="main">
      <header class="top">
        <div class="crumb">教师端 / <b>{{ title }}</b></div>
        <div class="chip">已确认 {{ stat.confirmedLessons || 0 }} 课时 · 待结算 ¥{{ formatMoney(stat.settleAmount) }}</div>
        <div class="spacer"></div>
        <el-dropdown trigger="click" @command="onCommand">
          <div class="who">
            <el-avatar :size="30" :src="avatar" class="ava">{{ initial }}</el-avatar>
            <span>{{ user.realName || user.username }} · 任课教师</span>
            <el-icon style="font-size: 12px; color: #7a8a84"><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人信息</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <div class="content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown, Calendar, Checked, List, Money, Odometer, Reading
} from '@element-plus/icons-vue'
import api from '../api'
import { clearAuth, setMenus, setUser, state } from '../store/user'
import { formatMoney } from '../utils/format'

const route = useRoute()
const router = useRouter()
const user = computed(() => state.user || {})
const menus = computed(() => state.menus || [])
const title = computed(() => route.meta.title || '我的工作台')
const avatar = computed(() => user.value.avatar || '')
const initial = computed(() => (user.value.realName || 'T').slice(0, 1))
const stat = reactive({ courseCount: 0, confirmedLessons: 0, settleAmount: 0 })

const ICONS = { dashboard: Odometer, course: Reading, checkin: Checked, settlement: Money, calendar: Calendar }
function iconOf(key) {
  return ICONS[key] || List
}
function isActive(path) {
  return path && (route.path === path || route.path.startsWith(path + '/'))
}

function onCommand(cmd) {
  if (cmd === 'profile') router.push('/teacher/profile')
  if (cmd === 'logout') logout()
}
async function logout() {
  try {
    await api.logout()
  } catch (e) {
    /* 忽略 */
  }
  clearAuth()
  router.replace('/login')
}

onMounted(async () => {
  try {
    if (!state.menus.length) setMenus(await api.menus())
    const data = await api.profile()
    setUser(data)
    const s = await api.teacherStats()
    stat.courseCount = s.courseCount
    stat.confirmedLessons = s.confirmedLessons
    stat.settleAmount = s.settleAmount
  } catch (e) {
    /* 401 已由拦截器处理 */
  }
})
</script>

<style scoped>
.shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
}
.side {
  width: 220px;
  flex: 0 0 220px;
  background: linear-gradient(180deg, #1e4a5f, #245f6f);
  color: #fff;
  padding: 18px 0;
  display: flex;
  flex-direction: column;
}
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px 18px;
  font-size: 16px;
  font-weight: 600;
}
.logo .mark {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: linear-gradient(135deg, #f2a03d, #e07b24);
  display: grid;
  place-items: center;
  color: #fff;
  font-weight: 700;
}
.logo .name small {
  display: block;
  font-size: 10px;
  font-weight: 400;
  opacity: 0.6;
  letter-spacing: 1px;
}
.nav .item a {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 40px;
  padding: 0 20px;
  font-size: 14px;
  opacity: 0.84;
  position: relative;
}
.nav .item a:hover {
  opacity: 1;
  background: rgba(255, 255, 255, 0.06);
}
.nav .item.on a {
  opacity: 1;
  background: rgba(255, 255, 255, 0.13);
  font-weight: 500;
}
.nav .item.on a::before {
  content: '';
  position: absolute;
  left: 0;
  top: 9px;
  bottom: 9px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: #f2a03d;
}
.nav .ic {
  font-size: 16px;
}
.side-foot {
  margin-top: auto;
  padding: 16px 20px 0;
  font-size: 12px;
  opacity: 0.72;
}
.side-foot .v {
  margin-top: 4px;
  font-size: 13px;
  opacity: 1;
}
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.top {
  height: 56px;
  background: #fff;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  padding: 0 22px;
  gap: 18px;
  flex: 0 0 56px;
}
.crumb {
  font-size: 13px;
  color: var(--t3);
}
.crumb b {
  color: var(--t1);
  font-weight: 500;
}
.chip {
  height: 30px;
  padding: 0 12px;
  border-radius: 15px;
  background: rgba(59, 125, 196, 0.1);
  color: var(--info);
  font-size: 12px;
  display: flex;
  align-items: center;
}
.spacer {
  flex: 1;
}
.who {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--t2);
  cursor: pointer;
  outline: none;
}
.ava {
  background: var(--info);
  color: #fff;
  font-size: 12px;
}
.content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}
</style>
