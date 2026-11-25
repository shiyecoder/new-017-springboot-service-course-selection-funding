import http from './request'

// 认证与个人中心
export const api = {
  login: (data) => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout'),
  profile: () => http.get('/auth/profile'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data),
  menus: () => http.get('/auth/menus'),
  children: () => http.get('/children'),
  dict: (type) => http.get(`/dict/${type}`),

  // 课程
  courseList: (params) => http.get('/course/list', { params }),
  coursePage: (params) => http.get('/course/page', { params }),
  courseDetail: (id) => http.get(`/course/${id}`),
  courseSave: (data, id) => (id ? http.put(`/course/${id}`, data) : http.post('/course', data)),
  courseAudit: (id, pass, remark) => http.put(`/course/${id}/audit`, { pass, remark }),
  courseDelete: (id) => http.delete(`/course/${id}`),
  myCourses: () => http.get('/course/mine'),

  // 选课
  enroll: (data) => http.post('/enrollment', data),
  cancelEnroll: (id) => http.delete(`/enrollment/${id}`),
  enrollPage: (params) => http.get('/enrollment/page', { params }),
  enrollByStudent: (id) => http.get(`/enrollment/student/${id}`),
  enrollByCourse: (id) => http.get(`/enrollment/course/${id}`),
  releaseEnroll: (id) => http.put(`/enrollment/${id}/release`),

  // 缴费
  bill: (studentId) => http.get('/pay/bill', { params: { studentId } }),
  pay: (data) => http.post('/pay', data),
  payPage: (params) => http.get('/pay/page', { params }),
  payByStudent: (id) => http.get(`/pay/student/${id}`),

  // 上课与考勤
  sessionPage: (params) => http.get('/session/page', { params }),
  sessionCreate: (data) => http.post('/session', data),
  sessionConfirm: (id) => http.put(`/session/${id}/confirm`),
  sessionRoster: (id) => http.get(`/session/${id}/roster`),
  sessionCheckin: (id, data) => http.post(`/session/${id}/checkin`, data),

  // 减免
  subsidyPage: (params) => http.get('/subsidy/page', { params }),
  subsidyApply: (data) => http.post('/subsidy', data),
  subsidyAudit: (id, pass, remark) => http.put(`/subsidy/${id}/audit`, { pass, remark }),
  subsidyByStudent: (id) => http.get(`/subsidy/student/${id}`),

  // 结算
  settlementList: (params) => http.get('/settlement/list', { params }),
  settlementPage: (params) => http.get('/settlement/page', { params }),
  settlementGenerate: (term) => http.post('/settlement/generate', { term }),
  settlementIssue: (id) => http.put(`/settlement/${id}/issue`),
  settlementExport: (term) => http.get('/settlement/export', { params: { term }, responseType: 'blob' }),

  // 学生
  studentPage: (params) => http.get('/student/page', { params }),
  studentList: (params) => http.get('/student/list', { params }),
  studentSave: (data, id) => (id ? http.put(`/student/${id}`, data) : http.post('/student', data)),
  studentDelete: (id) => http.delete(`/student/${id}`),

  // 公告
  noticeList: () => http.get('/notice/list'),
  noticePage: (params) => http.get('/notice/page', { params }),
  noticeSave: (data, id) => (id ? http.put(`/notice/${id}`, data) : http.post('/notice', data)),
  noticeStatus: (id, status) => http.put(`/notice/${id}/status`, { status }),
  noticeDelete: (id) => http.delete(`/notice/${id}`),

  // 系统
  userPage: (params) => http.get('/system/user/page', { params }),
  userSave: (data, id) => (id ? http.put(`/system/user/${id}`, data) : http.post('/system/user', data)),
  userResetPwd: (id, password) => http.put(`/system/user/${id}/password`, { password }),
  userToggle: (id) => http.put(`/system/user/${id}/status`),
  roleList: () => http.get('/system/role/list'),
  roleSave: (data) => http.post('/system/role', data),
  roleMenus: (id, menuIds) => http.put(`/system/role/${id}/menus`, { menuIds }),
  menuTree: () => http.get('/system/menu/tree'),
  menuAssignable: () => http.get('/system/menu/assignable'),
  logPage: (params) => http.get('/system/log/page', { params }),

  // 统计
  overview: () => http.get('/stats/overview'),
  charts: () => http.get('/stats/charts'),
  teacherStats: () => http.get('/stats/teacher')
}

export default api
