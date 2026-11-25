<template>
  <div>
    <div class="page-head">
      <div>
        <h1>选课大厅</h1>
        <p>{{ child ? `${child.name} · ${child.className}` : '请先选择孩子' }} 可选课程，同一时段只能选一门，满员自动进入候补</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="grade" placeholder="全部年级" clearable @change="load">
          <el-option v-for="g in grades" :key="g.value" :label="g.label" :value="g.value" />
        </el-select>
        <el-select v-model="category" placeholder="全部类别" clearable @change="load">
          <el-option v-for="c in categories" :key="c.value" :label="c.label" :value="c.value" />
        </el-select>
        <span class="grow"></span>
        <span class="sub-text">共 {{ rows.length }} 门课程</span>
      </div>
    </div>

    <div v-loading="loading" class="cards">
      <div v-for="c in rows" :key="c.id" class="course">
        <div class="cover">
          <img v-if="c.coverImage" :src="c.coverImage" alt="" />
          <span class="pill brand tag">{{ c.category }}</span>
          <span class="pill status" :class="COURSE_STATUS[c.status]?.type">{{ COURSE_STATUS[c.status]?.text }}</span>
        </div>
        <div class="body">
          <div class="title">{{ c.name }}</div>
          <div class="sub-text">{{ c.gradeRange }} · {{ formatWeekday(c.weekday) }} {{ c.timeSlot }}</div>
          <div class="desc">{{ c.intro }}</div>
          <div class="row">
            <span class="nums">¥{{ formatMoney(c.feePerLesson) }}<span class="sub-text"> /课时</span></span>
            <span class="sub-text">{{ c.totalLessons }} 课时</span>
          </div>
          <div class="row">
            <span class="sub-text">已报 {{ c.enrolledCount || 0 }} / {{ c.capacity }} 人</span>
            <span class="sub-text" v-if="c.waitCount">候补 {{ c.waitCount }} 人</span>
          </div>
          <div class="bar">
            <i :style="{ width: usedPct(c) + '%' }" :class="{ full: (c.remainCount || 0) <= 0 }"></i>
          </div>
          <div class="foot">
            <span class="nums">¥{{ formatMoney(c.feePerLesson * c.totalLessons) }}<span class="sub-text"> 全学期</span></span>
            <el-button
              type="primary"
              size="small"
              :disabled="(c.status !== 1 && c.status !== 2) || !child"
              @click="enroll(c)"
            >{{ (c.remainCount || 0) > 0 ? '立即选课' : '加入候补' }}</el-button>
          </div>
        </div>
      </div>
      <div v-if="!loading && !rows.length" class="empty">该条件下暂无可选课程</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { COURSE_STATUS, formatMoney, formatWeekday } from '../../utils/format'
import { childState } from '../../store/child'

const loading = ref(false)
const rows = ref([])
const grade = ref('')
const category = ref('')
const grades = ref([])
const categories = ref([])

const child = computed(() => childState.children.find((c) => c.id === childState.childId) || null)

function usedPct(c) {
  const cap = Number(c.capacity || 0)
  if (!cap) return 0
  return Math.min(Math.round(((c.enrolledCount || 0) / cap) * 100), 100)
}

async function load() {
  loading.value = true
  try {
    rows.value = await api.courseList({
      grade: grade.value || undefined,
      category: category.value || undefined
    })
  } finally {
    loading.value = false
  }
}

async function enroll(c) {
  if (!child.value) return ElMessage.warning('请先选择孩子')
  const wait = (c.remainCount || 0) <= 0
  await ElMessageBox.confirm(
    wait
      ? `「${c.name}」名额已满，将进入候补队列，有名额释放时按顺序录取。是否继续？`
      : `确认为 ${child.value.name} 选择「${c.name}」？${formatWeekday(c.weekday)} ${c.timeSlot} 上课。`,
    wait ? '加入候补' : '确认选课',
    { type: 'info' }
  )
  const data = await api.enroll({ courseId: c.id, studentId: child.value.id })
  ElMessage.success(data.waitNo ? `已进入候补，排在第 ${data.waitNo} 位` : '选课成功，请及时缴费')
  load()
}

onMounted(async () => {
  grades.value = await api.dict('grade')
  categories.value = await api.dict('course_category')
  if (child.value) grade.value = child.value.grade
  load()
})
</script>

<style scoped>
.cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-top: 16px;
  min-height: 180px;
}
.course {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  display: flex;
  flex-direction: column;
}
.cover {
  position: relative;
  height: 130px;
  background: #eef3f1;
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.tag {
  position: absolute;
  left: 10px;
  top: 10px;
}
.status {
  position: absolute;
  right: 10px;
  top: 10px;
}
.body {
  padding: 14px 16px 16px;
  display: flex;
  flex-direction: column;
  flex: 1;
}
.title {
  font-size: 15px;
  font-weight: 600;
  color: var(--t1);
  margin-bottom: 4px;
}
.desc {
  font-size: 12px;
  color: var(--t3);
  line-height: 1.7;
  margin: 8px 0 2px;
  height: 40px;
  overflow: hidden;
}
.row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
  font-size: 13px;
  color: var(--t2);
}
.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 12px;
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
