import { reactive } from 'vue'

// 家长端「当前孩子」：选课、课表、缴费、减免都以这个孩子为主体
const KEY = 'as_child_id'

export const childState = reactive({
  children: [],
  childId: Number(localStorage.getItem(KEY) || 0) || 0
})

export function setChildren(list) {
  childState.children = list || []
  if (!childState.children.find((c) => c.id === childState.childId)) {
    childState.childId = childState.children[0]?.id || 0
    localStorage.setItem(KEY, String(childState.childId))
  }
}

export function setChildId(id) {
  childState.childId = Number(id) || 0
  localStorage.setItem(KEY, String(childState.childId))
}

export function currentChild() {
  return childState.children.find((c) => c.id === childState.childId) || childState.children[0] || null
}
