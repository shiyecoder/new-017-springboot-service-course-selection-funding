import { reactive } from 'vue'

// 登录态集中存放：token / 用户信息 / 动态菜单，写 localStorage 便于刷新保持
const TOKEN_KEY = 'as_token'
const USER_KEY = 'as_user'

export const state = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: JSON.parse(localStorage.getItem(USER_KEY) || 'null'),
  menus: []
})

export function getToken() {
  return state.token || localStorage.getItem(TOKEN_KEY) || ''
}

export function setLogin(data) {
  state.token = data.token
  state.user = { ...data.userInfo, permissions: data.permissions || [], roleName: data.roleName }
  localStorage.setItem(TOKEN_KEY, data.token)
  localStorage.setItem(USER_KEY, JSON.stringify(state.user))
}

export function setUser(user) {
  state.user = { ...state.user, ...user }
  localStorage.setItem(USER_KEY, JSON.stringify(state.user))
}

export function setMenus(menus) {
  state.menus = menus || []
}

export function clearAuth() {
  state.token = ''
  state.user = null
  state.menus = []
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function role() {
  return state.user?.roleCode || ''
}

/** 三角色各自的首页 */
export function roleHome(r = role()) {
  if (r === 'teacher') return '/teacher/workbench'
  if (r === 'parent') return '/portal/courses'
  return '/dashboard'
}

export function hasPerm(code) {
  return (state.user?.permissions || []).includes(code)
}
