// 全局格式化函数：全系统统一调用，页面里不再各自拼字符串
const WEEK = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日']

export function formatDateTime(value) {
  if (!value) return '—'
  const s = String(value).replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : s
}

export function formatDate(value) {
  if (!value) return '—'
  const s = String(value).replace('T', ' ')
  return s.slice(0, 10)
}

/** 金额：千分位 + 两位小数，符号由样式单独渲染 */
export function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '0.00'
  const n = Number(value)
  if (Number.isNaN(n)) return '0.00'
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function formatWeekday(value) {
  return WEEK[Number(value)] || '—'
}

export function formatPercent(value, digits = 0) {
  const n = Number(value || 0)
  return `${n.toFixed(digits)}%`
}

/** 空值统一显示破折号，不出现 null / undefined */
export function dash(value) {
  return value === null || value === undefined || value === '' ? '—' : value
}

// ---------------- 状态字典（与后端 tinyint 一一对应） ----------------
export const COURSE_STATUS = {
  0: { text: '待审', type: 'warning' },
  1: { text: '可选', type: 'success' },
  2: { text: '已满', type: 'info' },
  3: { text: '已结课', type: 'info' }
}

export const PAY_STATUS = {
  0: { text: '未缴', type: 'warning' },
  1: { text: '已缴', type: 'success' },
  2: { text: '已减免', type: 'info' },
  3: { text: '已退', type: 'info' }
}

export const AUDIT_STATUS = {
  0: { text: '待审', type: 'warning' },
  1: { text: '通过', type: 'success' },
  2: { text: '驳回', type: 'danger' }
}

export const SETTLE_STATUS = {
  0: { text: '待确认', type: 'warning' },
  1: { text: '已发放', type: 'success' }
}

export const PAYMENT_STATUS = {
  0: { text: '待支付', type: 'warning' },
  1: { text: '已支付', type: 'success' },
  2: { text: '已退款', type: 'info' }
}

export const NOTICE_STATUS = {
  0: { text: '草稿', type: 'info' },
  1: { text: '已发布', type: 'success' },
  2: { text: '已下线', type: 'info' }
}

export const CONFIRM_STATUS = {
  0: { text: '待确认', type: 'warning' },
  1: { text: '已确认', type: 'success' }
}

export const ROLE_LABEL = {
  admin: { text: '教务管理员', type: 'brand' },
  teacher: { text: '任课教师', type: 'info' },
  parent: { text: '家长', type: 'warning' }
}
