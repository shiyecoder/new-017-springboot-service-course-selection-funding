<template>
  <div>
    <div class="page-head">
      <div>
        <h1>经费结算</h1>
        <p>按教师汇总已确认课时与金额；同一学期重复生成只更新课时，不会重复插入</p>
      </div>
      <div class="right">
        <el-button @click="exportExcel">导出 Excel</el-button>
        <el-button type="primary" :loading="generating" @click="generate">生成本学期结算</el-button>
      </div>
    </div>

    <div class="metrics" style="margin-bottom: 16px">
      <div class="metric">
        <div class="icon">时</div>
        <div><div class="value nums">{{ sum.lessons }}</div><div class="label">已确认课时（节）</div></div>
      </div>
      <div class="metric">
        <div class="icon orange">额</div>
        <div><div class="value nums">¥{{ formatMoney(sum.amount) }}</div><div class="label">应结算金额</div></div>
      </div>
      <div class="metric">
        <div class="icon blue">教</div>
        <div><div class="value nums">{{ sum.teachers }}</div><div class="label">涉及教师</div></div>
      </div>
      <div class="metric">
        <div class="icon green">发</div>
        <div><div class="value nums">{{ sum.issued }}</div><div class="label">已发放</div></div>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.term" placeholder="全部学期" clearable>
          <el-option label="2026 春季" value="2026 春季学期" />
          <el-option label="2025 秋季" value="2025 秋季学期" />
        </el-select>
        <el-select v-model="query.teacherId" placeholder="全部教师" clearable filterable>
          <el-option v-for="t in teachers" :key="t.id" :label="t.realName" :value="t.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="待确认" :value="0" />
          <el-option label="已发放" :value="1" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe show-summary :summary-method="summary">
        <el-table-column prop="teacherName" label="教师" width="120" />
        <el-table-column prop="courseName" label="课程" min-width="180" />
        <el-table-column prop="category" label="课程类别" width="110" />
        <el-table-column prop="term" label="学期" width="140" />
        <el-table-column label="实际课时" width="110" align="right">
          <template #default="{ row }"><span class="nums">{{ row.actualLessons }}</span></template>
        </el-table-column>
        <el-table-column label="课时单价" width="120" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.unitFee) }}</span></template>
        </el-table-column>
        <el-table-column label="结算金额" width="130" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.totalAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="SETTLE_STATUS[row.status]?.type">{{ SETTLE_STATUS[row.status]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="issue(row)">标记发放</el-button>
            <span v-else class="sub-text">已发放</span>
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
import { ElMessage } from 'element-plus'
import api from '../../api'
import { SETTLE_STATUS, formatMoney } from '../../utils/format'

const loading = ref(false)
const generating = ref(false)
const rows = ref([])
const total = ref(0)
const teachers = ref([])
const sum = reactive({ lessons: 0, amount: 0, teachers: 0, issued: 0 })
const query = reactive({ page: 1, size: 10, term: '2026 春季学期', teacherId: null, status: null })

async function load() {
  loading.value = true
  try {
    const data = await api.settlementPage({
      page: query.page, size: query.size,
      term: query.term || undefined,
      teacherId: query.teacherId || undefined,
      status: query.status === null || query.status === '' ? undefined : query.status
    })
    rows.value = data.records
    total.value = data.total
    await loadSum()
  } finally {
    loading.value = false
  }
}
async function loadSum() {
  const all = await api.settlementPage({ page: 1, size: 100, term: query.term || undefined })
  sum.lessons = all.records.reduce((s, r) => s + (r.actualLessons || 0), 0)
  sum.amount = all.records.reduce((s, r) => s + Number(r.totalAmount || 0), 0)
  sum.teachers = new Set(all.records.map((r) => r.teacherId)).size
  sum.issued = all.records.filter((r) => r.status === 1).length
}
function search() {
  query.page = 1
  load()
}
function reset() {
  Object.assign(query, { page: 1, term: '2026 春季学期', teacherId: null, status: null })
  load()
}
function summary({ columns, data }) {
  return columns.map((c, i) => {
    if (i === 0) return '合计'
    if (i === 4) return data.reduce((s, r) => s + (r.actualLessons || 0), 0)
    if (i === 6) return '¥' + formatMoney(data.reduce((s, r) => s + Number(r.totalAmount || 0), 0))
    return ''
  })
}
async function generate() {
  generating.value = true
  try {
    const res = await api.settlementGenerate(query.term || '2026 春季学期')
    ElMessage.success(`已生成：新增 ${res.created} 条，更新 ${res.updated} 条，合计 ¥${formatMoney(res.amount)}`)
    load()
  } finally {
    generating.value = false
  }
}
async function issue(row) {
  await api.settlementIssue(row.id)
  ElMessage.success('已标记发放')
  load()
}
async function exportExcel() {
  const resp = await api.settlementExport(query.term || '2026 春季学期')
  const blob = new Blob([resp.data], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = '课后服务经费结算表.xlsx'
  a.click()
  ElMessage.success('已导出')
}

onMounted(async () => {
  const users = await api.userPage({ page: 1, size: 100, roleCode: 'teacher' })
  teachers.value = users.records
  load()
})
</script>
