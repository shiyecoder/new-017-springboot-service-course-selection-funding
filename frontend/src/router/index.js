import { createRouter, createWebHashHistory } from 'vue-router'
import { getToken, role, roleHome } from '../store/user'

// 路由表：三端共用一张表，靠 meta.role 区分可访问角色
// 侧边栏菜单不读这张表，而是读后端 /api/auth/menus（菜单由库驱动）
const routes = [
  { path: '/login', component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: () => import('../layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { role: 'admin', title: '教务工作台' } },
      { path: 'admin/courses', component: () => import('../views/admin/Courses.vue'), meta: { role: 'admin', title: '课程管理' } },
      { path: 'admin/enrollments', component: () => import('../views/admin/Enrollments.vue'), meta: { role: 'admin', title: '选课管理' } },
      { path: 'admin/sessions', component: () => import('../views/admin/Sessions.vue'), meta: { role: 'admin', title: '上课与考勤' } },
      { path: 'admin/subsidies', component: () => import('../views/admin/Subsidies.vue'), meta: { role: 'admin', title: '减免审核' } },
      { path: 'admin/settlements', component: () => import('../views/admin/Settlements.vue'), meta: { role: 'admin', title: '经费结算' } },
      { path: 'admin/payments', component: () => import('../views/admin/Payments.vue'), meta: { role: 'admin', title: '缴费记录' } },
      { path: 'admin/students', component: () => import('../views/admin/Students.vue'), meta: { role: 'admin', title: '学生档案' } },
      { path: 'admin/notices', component: () => import('../views/admin/Notices.vue'), meta: { role: 'admin', title: '公告管理' } },
      { path: 'system/users', component: () => import('../views/system/Users.vue'), meta: { role: 'admin', title: '用户管理' } },
      { path: 'system/roles', component: () => import('../views/system/Roles.vue'), meta: { role: 'admin', title: '角色管理' } },
      { path: 'system/menus', component: () => import('../views/system/Menus.vue'), meta: { role: 'admin', title: '菜单管理' } },
      { path: 'system/logs', component: () => import('../views/system/OpLogs.vue'), meta: { role: 'admin', title: '操作日志' } },
      { path: 'profile', component: () => import('../views/Profile.vue'), meta: { role: 'admin', title: '个人信息' } }
    ]
  },
  {
    path: '/teacher',
    component: () => import('../layout/TeacherLayout.vue'),
    redirect: '/teacher/workbench',
    children: [
      { path: 'workbench', component: () => import('../views/teacher/Workbench.vue'), meta: { role: 'teacher', title: '我的工作台' } },
      { path: 'courses', component: () => import('../views/teacher/MyCourses.vue'), meta: { role: 'teacher', title: '我的课程' } },
      { path: 'checkin', component: () => import('../views/teacher/Checkin.vue'), meta: { role: 'teacher', title: '上课点名' } },
      { path: 'settlement', component: () => import('../views/teacher/Settlement.vue'), meta: { role: 'teacher', title: '课时与结算' } },
      { path: 'profile', component: () => import('../views/Profile.vue'), meta: { role: 'teacher', title: '个人信息' } }
    ]
  },
  {
    path: '/portal',
    component: () => import('../layout/PortalLayout.vue'),
    redirect: '/portal/courses',
    children: [
      { path: 'courses', component: () => import('../views/portal/CourseHall.vue'), meta: { role: 'parent', title: '选课大厅' } },
      { path: 'enrollments', component: () => import('../views/portal/MyEnroll.vue'), meta: { role: 'parent', title: '我的选课' } },
      { path: 'timetable', component: () => import('../views/portal/Timetable.vue'), meta: { role: 'parent', title: '我的课表' } },
      { path: 'payments', component: () => import('../views/portal/Payments.vue'), meta: { role: 'parent', title: '缴费' } },
      { path: 'subsidies', component: () => import('../views/portal/Subsidy.vue'), meta: { role: 'parent', title: '减免申请' } },
      { path: 'notices', component: () => import('../views/portal/Notices.vue'), meta: { role: 'parent', title: '公告' } },
      { path: 'profile', component: () => import('../views/Profile.vue'), meta: { role: 'parent', title: '个人信息' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 路由守卫：未登录去登录页；登录后访问不属于自己的端则回各自首页
router.beforeEach((to) => {
  if (to.path === '/login') {
    return true
  }
  if (!getToken()) {
    return '/login'
  }
  const need = to.meta?.role
  const current = role()
  if (need && current && need !== current) {
    return roleHome(current)
  }
  return true
})

export default router
