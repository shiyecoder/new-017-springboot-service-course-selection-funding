<template>
  <div class="shell">
    <aside class="side">
      <div class="logo">
        <span class="mark">课</span>
        <span class="name">课后服务<small>AFTER-SCHOOL HUB</small></span>
      </div>
      <nav class="nav">
        <template v-for="(m, i) in menus" :key="m.id || i">
          <div v-if="!m.children || !m.children.length" class="item" :class="{ on: isActive(m.path) }">
            <router-link :to="m.path || '/'">
              <el-icon class="ic"><component :is="iconOf(m.icon)" /></el-icon>
              <span>{{ m.name }}</span>
            </router-link>
          </div>
          <template v-else>
            <div class="group">{{ m.name }}</div>
            <div
              v-for="c in m.children"
              :key="c.id"
              class="item"
              :class="{ on: isActive(c.path) }"
            >
              <router-link :to="c.path">
                <el-icon class="ic"><component :is="iconOf(c.icon)" /></el-icon>
                <span>{{ c.name }}</span>
              </router-link>
            </div>
          </template>
        </template>
      </nav>
    </aside>

    <div class="main">
      <header class="top">
        <div class="crumb">教务管理 / <b>{{ title }}</b></div>
        <div class="chip">2026 春季学期 · 第 7 周</div>
        <div class="spacer"></div>
        <el-dropdown trigger="click" @command="onCommand">
          <div class="who">
            <el-avatar :size="30" :src="avatar" class="ava">{{ initial }}</el-avatar>
            <span>{{ user.realName || user.username }} · {{ roleLabel }}</span>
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
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown, Avatar, Bell, Calendar, Checked, Coin, CreditCard, Document, Key,
  List, Money, Odometer, Reading, User, Wallet
} from '@element-plus/icons-vue'
import api from '../api'
import { clearAuth, setMenus, setUser, state } from '../store/user'

const route = useRoute()
const router = useRouter()
const user = computed(() => state.user || {})
const menus = computed(() => state.menus || [])
const title = computed(() => route.meta.title || '教务工作台')
const roleLabel = computed(() => user.value.roleName || '教务管理员')
const avatar = computed(() => user.value.avatar || '')
const initial = computed(() => (user.value.realName || 'A').slice(0, 1))

const ICONS = {
  dashboard: Odometer, course: Reading, enroll: List, session: Calendar, checkin: Checked,
  subsidy: Wallet, settlement: Money, payment: CreditCard, student: Avatar, notice: Bell,
  user: User, role: Key, menu: List, log: Document, money: Coin, calendar: Calendar
}
function iconOf(key) {
  return ICONS[key] || List
}

function isActive(path) {
  return path && (route.path === path || route.path.startsWith(path + '/'))
}

async function loadMenus() {
  if (!state.menus.length) {
    setMenus(await api.menus())
  }
}

async function refreshProfile() {
  const data = await api.profile()
  setUser({ ...data, roleName: data.roleName })
}

function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'logout') {
    logout()
  }
}

async function logout() {
  try {
    await api.logout()
  } catch (e) {
    // 退出接口失败也要清本地登录态
  }
  clearAuth()
  router.replace('/login')
}

onMounted(async () => {
  try {
    await loadMenus()
    await refreshProfile()
  } catch (e) {
    // 401 已由拦截器跳登录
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
  background: #245f51;
  color: #fff;
  padding: 18px 0;
  overflow-y: auto;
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
.nav .group {
  font-size: 11px;
  opacity: 0.5;
  padding: 14px 20px 6px;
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
  background: rgba(255, 255, 255, 0.12);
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
  opacity: 0.9;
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
  background: var(--brand-100);
  color: var(--brand);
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
  background: var(--brand);
  color: #fff;
  font-size: 12px;
}
.content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}
</style>
