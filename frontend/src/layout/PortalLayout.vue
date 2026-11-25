<template>
  <div class="portal">
    <header class="pnav">
      <div class="logo">
        <span class="mark">课</span>
        <span class="name">课后服务</span>
      </div>
      <nav>
        <router-link
          v-for="m in menus"
          :key="m.id"
          :to="m.path"
          :class="{ on: isActive(m.path) }"
        >{{ m.name }}</router-link>
      </nav>
      <div class="spacer"></div>
      <el-select v-model="childId" class="child" placeholder="选择孩子" @change="onChildChange">
        <el-option
          v-for="c in children"
          :key="c.id"
          :value="c.id"
          :label="`${c.name} · ${c.className}`"
        />
      </el-select>
      <el-dropdown trigger="click" @command="onCommand">
        <div class="who">
          <el-avatar :size="30" :src="avatar" class="ava">{{ initial }}</el-avatar>
          <span>{{ user.realName || user.username }}</span>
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
    <main class="pbody">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown } from '@element-plus/icons-vue'
import api from '../api'
import { clearAuth, setMenus, setUser, state } from '../store/user'
import { childState, setChildId, setChildren } from '../store/child'

const route = useRoute()
const router = useRouter()
const user = computed(() => state.user || {})
const menus = computed(() => state.menus || [])
const children = computed(() => childState.children)
const childId = computed({
  get: () => childState.childId,
  set: (v) => setChildId(v)
})
const avatar = computed(() => user.value.avatar || '')
const initial = computed(() => (user.value.realName || 'P').slice(0, 1))

function isActive(path) {
  return path && route.path === path
}
function onChildChange() {
  // 切换孩子后重新进入当前页，页面 onMounted 会按新孩子取数
  router.replace({ path: route.path, query: { t: Date.now() } })
}
function onCommand(cmd) {
  if (cmd === 'profile') router.push('/portal/profile')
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
    setUser(await api.profile())
    setChildren(await api.children())
  } catch (e) {
    /* 401 已由拦截器处理 */
  }
})
</script>

<style scoped>
.portal {
  min-height: 100vh;
  background: #f6f3ec;
}
.pnav {
  height: 64px;
  background: #fff;
  border-bottom: 1px solid #e8e3d8;
  display: flex;
  align-items: center;
  padding: 0 40px;
  gap: 26px;
  position: sticky;
  top: 0;
  z-index: 10;
}
.logo {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 16px;
  font-weight: 600;
  color: var(--t1);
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
.pnav nav {
  display: flex;
  gap: 24px;
  font-size: 14px;
  color: var(--t2);
}
.pnav nav a {
  padding: 4px 0;
  border-bottom: 2px solid transparent;
}
.pnav nav a.on {
  color: var(--brand);
  font-weight: 600;
  border-bottom-color: var(--brand);
}
.spacer {
  flex: 1;
}
.child {
  width: 220px;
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
  background: var(--accent);
  color: #fff;
  font-size: 12px;
}
.pbody {
  padding: 26px 40px 40px;
  max-width: 1440px;
  margin: 0 auto;
}
</style>
