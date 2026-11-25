<template>
  <div>
    <div class="page-head">
      <div>
        <h1>选课管理</h1>
        <p>查看全部选课记录，处理退课与名额释放；未缴费记录可手工释放给候补学生</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button @click="exportCsv">导出选课明细</el-button>
      </div>
    </div>

    <div class="metrics" style="margin-bottom: 16px">
      <div class="metric">
        <div class="icon">选</div>
        <div><div class="value nums">{{ stat.total }}</div><div class="label">选课记录</div></div>
      </div>
      <div class="metric">
        <div class="icon orange">候</div>
        <div><div class="value nums">{{ stat.wait }}</div><div class="label">候补排队中</div></div>
      </div>
      <div class="metric">
        <div class="icon blue">退</div>
        <div><div class="value nums">{{ stat.refund }}</div><div class="label">已退课</div></div>
      </div>
      <div class="metric">
        <div class="icon green">未</div>
        <div><div class="value nums">{{ stat.unpaid }}</div><div class="label">未缴费</div></div>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.studentName" placeholder="学生姓名" clearable />
        <el-select v-model="query.courseId" placeholder="全部课程" clearable filterable>
          <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="query.payStatus" placeholder="缴费状态" clearable>
          <el-option label="未缴" :value="0" />
          <el-option label="已缴" :value="1" />
          <el-option label="已减免" :value="2" />
          <el-option label="已退" :value="3" />
        </el-select>
        <el-select v-model="query.term" placeholder="全部学期" clearable>
          <el-option label="2026 春季" value="2026春" />
          <el-option label="2025 秋季" value="2025秋" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="学生" min-width="150">
          <template #default="{ row }">
            <div style="color: var(--t1); font-weight: 500">{{ row.studentName }}</div>
            <div class="sub-text">{{ row.grade }} · 家长 {{ row.parentName }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="className" label="行政班" width="130" />
        <el-table-column prop="courseName" label="课程" min-width="170" />
        <el-table-column label="上课时段" width="150">
          <template #default="{ row }">{{ formatWeekday(row.weekday) }} {{ row.timeSlot }}</template>
        </el-table-column>
        <el-table-column label="应缴" width="110" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="缴费状态" width="110" align="center">
          <template #default="{ row }">
            <span class="pill" :class="PAY_STATUS[row.payStatus]?.type">{{ PAY_STATUS[row.payStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="候补" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.waitNo > 0" class="pill warning">第 {{ row.waitNo }} 位</span>
            <span v-else class="sub-text">正式</span>
          </template>
        </el-table-column>
        <el-table-column label="选课时间" width="160">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.enrollTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="right">
          <template #default="{ row }">
            <el-button
              v-if="row.payStatus !== 3"
              link type="primary" @click="release(row)"
            >释放名额</el-button>
            <span v-else class="sub-text">已退课</span>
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { PAY_STATUS, formatDateTime, formatMoney, formatWeekday } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const courses = ref([])
const stat = reactive({ total: 0, wait: 0, refund: 0, unpaid: 0 })
const query = reactive({ page: 1, size: 10, studentName: '', courseId: null, payStatus: null, term: '' })

async function load() {
  loading.value = true
  try {
    const data = await api.enrollPage({
      page: query.page, size: query.size,
      studentName: query.studentName || undefined,
      courseId: query.courseId || undefined,
      payStatus: query.payStatus === null || query.payStatus === '' ? undefined : query.payStatus,
      term: query.term || undefined
    })
    rows.value = data.records
    total.value = data.total
    const all = await api.enrollPage({ page: 1, size: 1 })
    stat.total = all.total
  } finally {
    loading.value = false
  }
}
async function loadStat() {
  const [wait, refund, unpaid] = await Promise.all([
    api.enrollPage({ page: 1, size: 1, payStatus: 0 }),
    api.enrollPage({ page: 1, size: 1, payStatus: 3 }),
    api.enrollPage({ page: 1, size: 1, payStatus: 0 })
  ])
  stat.refund = refund.total
  stat.unpaid = unpaid.total
  const all = await api.enrollPage({ page: 1, size: 100 })
  stat.wait = all.records.filter((r) => r.waitNo > 0).length
}
function search() {
  query.page = 1
  load()
}
function reset() {
  Object.assign(query, { page: 1, studentName: '', courseId: null, payStatus: null, term: '' })
  load()
}
async function release(row) {
  await ElMessageBox.confirm(
    `确认释放「${row.studentName}」在「${row.courseName}」的名额？候补学生将自动补位。`,
    '释放名额', { type: 'warning', confirmButtonText: '释放', cancelButtonText: '取消' }
  )
  await api.releaseEnroll(row.id)
  ElMessage.success('已释放，候补已补位')
  load()
}
function exportCsv() {
  const head = ['学生', '行政班', '课程', '时段', '应缴', '缴费状态', '候补位次', '选课时间']
  const lines = [head.join(',')]
  rows.value.forEach((r) => {
    lines.push([
      r.studentName, r.className, r.courseName, `${formatWeekday(r.weekday)} ${r.timeSlot}`,
      r.amount, PAY_STATUS[r.payStatus]?.text, r.waitNo || '正式', formatDateTime(r.enrollTime)
    ].join(','))
  })
  const blob = new Blob(['\ufeFF' + lines.join('\n')], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '选课明细.csv'
  a.click()
  ElMessage.success('已导出当前页数据')
}

onMounted(async () => {
  const data = await api.coursePage({ page: 1, size: 100 })
  courses.value = data.records
  await load()
  await loadStat()
})
</script>
