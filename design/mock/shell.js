// 设计稿骨架：侧边栏 / 顶栏 / 门户导航，按角色渲染，页面之间可点击跳转
const ADMIN_NAV = [
  { g: '教务管理' },
  { k: 'dashboard', t: '工作台', h: 'admin-dashboard.html' },
  { k: 'course', t: '课程管理', h: 'admin-course.html' },
  { k: 'enroll', t: '选课管理', h: 'admin-enroll.html' },
  { k: 'session', t: '上课与考勤', h: 'admin-session.html' },
  { g: '经费' },
  { k: 'subsidy', t: '减免审核', h: 'admin-subsidy.html' },
  { k: 'settlement', t: '经费结算', h: 'admin-settlement.html' },
  { g: '基础数据' },
  { k: 'student', t: '学生档案', h: 'admin-student.html' },
  { k: 'notice', t: '公告管理', h: 'admin-notice.html' },
  { k: 'user', t: '用户与角色', h: 'admin-user.html' }
]
const TEACHER_NAV = [
  { k: 'workbench', t: '我的工作台', h: 'teacher-workbench.html' },
  { k: 'mycourse', t: '我的课程', h: 'teacher-course.html' },
  { k: 'checkin', t: '上课点名', h: 'teacher-checkin.html' },
  { k: 'mysettle', t: '课时与结算', h: 'teacher-settle.html' }
]

const Shell = {
  admin(active, title, crumb, role = 'admin') {
    const nav = ADMIN_NAV.map((n) =>
      n.g ? `<div class="nav-g">${n.g}</div>`
        : `<a class="${n.k === active ? 'on' : ''}" href="${n.h}">${n.t}</a>`
    ).join('')
    document.getElementById('side').innerHTML = `
      <div class="logo"><span class="mark">课</span><span>课后服务<small>AFTER-SCHOOL HUB</small></span></div>
      <div class="nav">${nav}</div>`
    document.getElementById('top').innerHTML = `
      <div class="crumb">教务管理 / <b>${title}</b></div>
      <div class="chip">2026 春季学期 · 第 7 周</div>
      <div class="sp"></div>
      <div class="who"><span class="ava">李</span><span>李文静 · 教务管理员</span></div>`
  },

  teacher(active, title) {
    const nav = TEACHER_NAV.map((n) =>
      `<a class="${n.k === active ? 'on' : ''}" href="${n.h}">${n.t}</a>`
    ).join('')
    document.getElementById('side').innerHTML = `
      <div class="logo"><span class="mark">课</span><span>教师工作台<small>TEACHER DESK</small></span></div>
      <div class="nav">${nav}</div>`
    document.getElementById('top').innerHTML = `
      <div class="crumb">教师端 / <b>${title}</b></div>
      <div class="chip">本学期 3 门课 · 42 课时</div>
      <div class="sp"></div>
      <div class="who"><span class="ava teacher">周</span><span>周明远 · 科技类教师</span></div>`
  },

  parent(active, title) {
    const items = [
      ['home', '选课大厅', 'parent-home.html'],
      ['myenroll', '我的选课', 'parent-enroll.html'],
      ['timetable', '课表', 'parent-timetable.html'],
      ['pay', '缴费', 'parent-pay.html'],
      ['notice', '公告', 'parent-notice.html']
    ]
    document.body.innerHTML = `
      <div class="pnav">
        <div class="logo"><span class="mark">课</span><span style="font-weight:600;font-size:16px">课后服务</span></div>
        <nav>${items.map(([k, t, h]) => `<a class="${k === active ? 'on' : ''}" href="${h}">${t}</a>`).join('')}</nav>
        <div class="sp" style="flex:1"></div>
        <div class="chip">当前孩子：王梓萱 · 三年级(2)班</div>
        <div class="who"><span class="ava parent">王</span><span>王海涛</span></div>
      </div>
      <div class="pbody">${document.getElementById('pcontent').innerHTML}</div>`
  }
}
