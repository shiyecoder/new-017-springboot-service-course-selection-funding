<template>
  <div>
    <div class="page-head">
      <div>
        <h1>课程管理</h1>
        <p>发布、审核与维护本学期课后服务课程，名额与课时费在此配置</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">+ 新建课程</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="课程名称" clearable />
        <el-select v-model="query.category" placeholder="全部类别" clearable>
          <el-option v-for="c in categories" :key="c.value" :label="c.label" :value="c.value" />
        </el-select>
        <el-select v-model="query.gradeRange" placeholder="适用年级" clearable>
          <el-option v-for="g in gradeRanges" :key="g" :label="g" :value="g" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="待审" :value="0" />
          <el-option label="可选" :value="1" />
          <el-option label="已满" :value="2" />
          <el-option label="已结课" :value="3" />
        </el-select>
        <el-select v-model="query.term" placeholder="全部学期" clearable>
          <el-option label="2026 春季" value="2026春" />
          <el-option label="2025 秋季" value="2025秋" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="课程名称" min-width="230">
          <template #default="{ row }">
            <div class="course-cell">
              <img :src="row.coverImage" alt="" />
              <div>
                <div class="name">{{ row.name }}</div>
                <div class="sub-text">{{ row.courseNo }} · {{ row.term }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类别" width="100" />
        <el-table-column prop="teacherName" label="任课教师" width="110" />
        <el-table-column prop="gradeRange" label="适用年级" width="110" />
        <el-table-column label="名额" width="150">
          <template #default="{ row }">
            <div class="quota">
              <span class="nums">{{ row.enrolledCount }}/{{ row.capacity }}</span>
              <span class="bar"><i :class="barClass(row)" :style="{ width: ratio(row) + '%' }"></i></span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="totalLessons" label="总课时" width="90" align="right" />
        <el-table-column label="课时费" width="100" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.feePerLesson) }}</span></template>
        </el-table-column>
        <el-table-column label="上课时间" width="140">
          <template #default="{ row }">{{ formatWeekday(row.weekday) }} {{ row.timeSlot }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <span class="pill" :class="COURSE_STATUS[row.status]?.type">{{ COURSE_STATUS[row.status]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 0" link type="warning" @click="openAudit(row)">审核</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>

    <!-- 新建 / 编辑 -->
    <el-dialog v-model="dialog" :title="form.id ? '编辑课程' : '新建课程'" width="600px">
      <el-form :model="form" label-width="92px">
        <el-form-item label="课程名称" required>
          <el-input v-model="form.name" placeholder="如：趣味编程 · Scratch" />
        </el-form-item>
        <el-form-item label="类别" required>
          <el-select v-model="form.category" style="width: 220px">
            <el-option v-for="c in categories" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="任课教师" required>
          <el-select v-model="form.teacherId" filterable style="width: 220px">
            <el-option v-for="t in teachers" :key="t.id" :label="t.realName" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用年级" required>
          <el-select v-model="form.gradeRange" style="width: 220px">
            <el-option v-for="g in gradeRanges" :key="g" :label="g" :value="g" />
          </el-select>
        </el-form-item>
        <el-form-item label="上课时间" required>
          <el-select v-model="form.weekday" style="width: 120px; margin-right: 10px">
            <el-option v-for="d in [1, 2, 3, 4, 5, 6]" :key="d" :label="formatWeekday(d)" :value="d" />
          </el-select>
          <el-select v-model="form.timeSlot" style="width: 160px">
            <el-option label="15:40-16:20" value="15:40-16:20" />
            <el-option label="16:30-17:10" value="16:30-17:10" />
            <el-option label="09:00-09:40" value="09:00-09:40" />
          </el-select>
        </el-form-item>
        <el-form-item label="名额 / 总课时" required>
          <el-input-number v-model="form.capacity" :min="1" :max="200" controls-position="right" style="width: 120px" />
          <span style="margin: 0 10px; color: var(--t3)">/</span>
          <el-input-number v-model="form.totalLessons" :min="1" :max="60" controls-position="right" style="width: 120px" />
        </el-form-item>
        <el-form-item label="每课时费用" required>
          <el-input-number v-model="form.feePerLesson" :min="0" :precision="2" :step="1" controls-position="right" style="width: 160px" />
          <span class="sub-text" style="margin-left: 8px">元 / 课时</span>
        </el-form-item>
        <el-form-item label="课程封面">
          <ImageUpload v-model="form.coverImage" biz-type="course_cover" />
        </el-form-item>
        <el-form-item label="课程介绍">
          <el-input v-model="form.intro" type="textarea" :rows="3" placeholder="介绍课程内容、适合对象与材料要求" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 审核 -->
    <el-dialog v-model="auditDialog" title="审核课程" width="460px">
      <p style="margin: 0 0 12px">{{ auditRow?.name }}</p>
      <el-input v-model="auditRemark" type="textarea" :rows="3" placeholder="审核意见（驳回时必填）" />
      <template #footer>
        <el-button @click="auditDialog = false">取消</el-button>
        <el-button type="danger" @click="doAudit(false)">驳回</el-button>
        <el-button type="primary" @click="doAudit(true)">通过并发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import ImageUpload from '../../components/ImageUpload.vue'
import { COURSE_STATUS, formatMoney, formatWeekday } from '../../utils/format'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const categories = ref([])
const teachers = ref([])
const gradeRanges = ['一至二年级', '一至三年级', '一至四年级', '二至五年级', '二至六年级', '三至四年级', '三至五年级', '三至六年级', '四至六年级', '五至六年级']

const query = reactive({ page: 1, size: 10, keyword: '', category: '', gradeRange: '', status: null, term: '' })

const dialog = ref(false)
const auditDialog = ref(false)
const auditRow = ref(null)
const auditRemark = ref('')
const form = reactive(emptyForm())

function emptyForm() {
  return {
    id: null, name: '', category: '科技', teacherId: null, gradeRange: '三至五年级',
    capacity: 30, totalLessons: 16, feePerLesson: 12, weekday: 4, timeSlot: '15:40-16:20',
    coverImage: '', intro: '', term: '2026春'
  }
}

function ratio(row) {
  return row.capacity ? Math.min(100, Math.round((row.enrolledCount / row.capacity) * 100)) : 0
}
function barClass(row) {
  const r = ratio(row)
  return r >= 100 ? 'full' : r >= 80 ? 'warn' : ''
}

async function load() {
  loading.value = true
  try {
    const data = await api.coursePage({
      page: query.page, size: query.size,
      keyword: query.keyword || undefined,
      category: query.category || undefined,
      gradeRange: query.gradeRange || undefined,
      status: query.status === null || query.status === '' ? undefined : query.status,
      term: query.term || undefined
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}
function search() {
  query.page = 1
  load()
}
function reset() {
  Object.assign(query, { page: 1, keyword: '', category: '', gradeRange: '', status: null, term: '' })
  load()
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, {
    id: row.id, name: row.name, category: row.category, teacherId: row.teacherId,
    gradeRange: row.gradeRange, capacity: row.capacity, totalLessons: row.totalLessons,
    feePerLesson: Number(row.feePerLesson), weekday: row.weekday, timeSlot: row.timeSlot,
    coverImage: row.coverImage, intro: row.intro, term: row.term
  })
  dialog.value = true
}
async function save() {
  if (!form.name || !form.teacherId) {
    ElMessage.warning('请填写课程名称并选择任课教师')
    return
  }
  saving.value = true
  try {
    await api.courseSave(form, form.id)
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}
function openAudit(row) {
  auditRow.value = row
  auditRemark.value = ''
  auditDialog.value = true
}
async function doAudit(pass) {
  if (!pass && !auditRemark.value) {
    ElMessage.warning('驳回请填写审核意见')
    return
  }
  await api.courseAudit(auditRow.value.id, pass, auditRemark.value)
  ElMessage.success(pass ? '已通过并发布' : '已驳回')
  auditDialog.value = false
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除课程「${row.name}」？已有学生选课的课程不能删除。`, '删除确认', {
    type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
  })
  await api.courseDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  categories.value = await api.dict('course_category').then((l) => l.map((d) => ({ label: d.label, value: d.value })))
  const users = await api.userPage({ page: 1, size: 100, roleCode: 'teacher' })
  teachers.value = users.records
  load()
})
</script>

<style scoped>
.course-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.course-cell img {
  width: 52px;
  height: 38px;
  border-radius: 6px;
  object-fit: cover;
  flex: 0 0 52px;
}
.course-cell .name {
  color: var(--t1);
  font-weight: 500;
}
.quota {
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
