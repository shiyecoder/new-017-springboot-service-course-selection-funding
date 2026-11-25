<template>
  <div>
    <div class="page-head">
      <div>
        <h1>我的课程</h1>
        <p>本人本学期承担的课后服务课程；点击「查看名单」可看已选课的学生与缴费状态</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div v-loading="loading" class="cards">
      <div v-for="c in rows" :key="c.courseId" class="course">
        <div class="cover">
          <img v-if="c.coverImage" :src="c.coverImage" alt="" />
          <div class="tagline">
            <span class="pill brand">{{ c.category }}</span>
          </div>
        </div>
        <div class="body">
          <div class="title">{{ c.courseName }}</div>
          <div class="sub-text">{{ c.gradeRange }} · {{ formatWeekday(c.weekday) }} {{ c.timeSlot }}</div>
          <div class="row">
            <span class="sub-text">已选 {{ c.enrolledCount || 0 }} / {{ c.capacity }} 人</span>
            <span class="sub-text">课时 {{ c.confirmedLessons || 0 }}/{{ c.totalLessons }}</span>
          </div>
          <div class="bar"><i :style="{ width: progress(c) + '%' }"></i></div>
          <div class="foot">
            <span class="nums">¥{{ formatMoney(c.feePerLesson) }}/课时</span>
            <el-button link type="primary" @click="viewRoster(c)">查看名单</el-button>
          </div>
        </div>
      </div>
      <div v-if="!loading && !rows.length" class="empty">本学期暂无排课</div>
    </div>

    <el-drawer v-model="drawer" :title="`${current?.courseName || ''} · 学生名单`" size="560px">
      <div class="sub-text" style="margin-bottom: 10px">
        共 {{ roster.length }} 人 ·
        {{ formatWeekday(current?.weekday) }} {{ current?.timeSlot }} · {{ current?.gradeRange }}
      </div>
      <el-table :data="roster" size="small">
        <el-table-column type="index" label="#" width="52" />
        <el-table-column prop="studentName" label="学生" width="110" />
        <el-table-column prop="className" label="班级" min-width="120" />
        <el-table-column label="缴费" width="100">
          <template #default="{ row }">
            <span class="pill" :class="PAY_STATUS[row.payStatus]?.type">{{ PAY_STATUS[row.payStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="家长" width="100">
          <template #default="{ row }"><span class="sub-text">{{ dash(row.parentName) }}</span></template>
        </el-table-column>
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import api from '../../api'
import { PAY_STATUS, dash, formatMoney, formatWeekday } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const drawer = ref(false)
const current = ref(null)
const roster = ref([])

function progress(c) {
  const total = Number(c.totalLessons || 0)
  if (!total) return 0
  return Math.min(Math.round(((c.confirmedLessons || 0) / total) * 100), 100)
}

async function load() {
  loading.value = true
  try {
    rows.value = await api.myCourses()
  } finally {
    loading.value = false
  }
}
async function viewRoster(c) {
  current.value = c
  drawer.value = true
  roster.value = await api.enrollByCourse(c.courseId)
}

onMounted(load)
</script>

<style scoped>
.cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  min-height: 160px;
}
.course {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}
.cover {
  position: relative;
  height: 132px;
  background: #eef3f1;
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.tagline {
  position: absolute;
  left: 10px;
  top: 10px;
}
.body {
  padding: 14px 16px 16px;
}
.title {
  font-size: 15px;
  font-weight: 600;
  color: var(--t1);
  margin-bottom: 4px;
}
.row {
  display: flex;
  justify-content: space-between;
  margin: 10px 0 6px;
}
.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed var(--line);
  font-size: 13px;
  color: var(--t2);
}
.empty {
  grid-column: 1 / -1;
  padding: 80px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
  background: #fff;
  border: 1px dashed var(--line);
  border-radius: 12px;
}
</style>
