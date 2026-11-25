<template>
  <div>
    <div class="page-head">
      <div>
        <h1>上课与考勤</h1>
        <p>教师每次课后登记实到人数并确认课时，确认后的课时才计入经费结算</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <div class="flex">
      <div class="card" style="flex: 1; min-width: 0">
        <div class="filters">
          <el-select v-model="query.courseId" placeholder="全部课程" clearable filterable>
            <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-select v-model="query.confirmed" placeholder="确认状态" clearable>
            <el-option label="待确认" :value="0" />
            <el-option label="已确认" :value="1" />
          </el-select>
          <el-select v-model="query.term" placeholder="全部学期" clearable>
            <el-option label="2026 春季" value="2026春" />
            <el-option label="2025 秋季" value="2025秋" />
          </el-select>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>

        <el-table :data="rows" v-loading="loading" stripe highlight-current-row @current-change="pick">
          <el-table-column label="第几次" width="90" align="center">
            <template #default="{ row }"><span class="nums">{{ row.seq }}</span></template>
          </el-table-column>
          <el-table-column label="上课日期" width="120">
            <template #default="{ row }"><span class="nums">{{ formatDate(row.sessionDate) }}</span></template>
          </el-table-column>
          <el-table-column prop="courseName" label="课程" min-width="170" />
          <el-table-column prop="teacherName" label="教师" width="100" />
          <el-table-column label="应到 / 实到" width="120" align="center">
            <template #default="{ row }">
              <span class="nums">{{ row.shouldAttend }} / {{ row.attendance }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <span class="pill" :class="CONFIRM_STATUS[row.confirmed]?.type">
                {{ CONFIRM_STATUS[row.confirmed]?.text }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="openRoster(row)">名单</el-button>
              <el-button v-if="row.confirmed === 0" link type="warning" @click.stop="confirmOne(row)">确认</el-button>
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

      <div class="card roster" v-if="current">
        <div class="card-head">
          <h2>点名名单</h2>
          <div class="right"><span class="sub-text">实到 {{ presentCount }} / {{ roster.length }}</span></div>
        </div>
        <div class="meta">
          第 {{ current.seq }} 次课 · {{ formatDate(current.sessionDate) }} · {{ current.courseName }}
        </div>
        <div class="list">
          <div class="stu" v-for="a in roster" :key="a.studentId">
            <span class="box" :class="{ no: a.present === 0 }">{{ a.present ? '✓' : '' }}</span>
            <span :style="a.present ? '' : 'color: var(--danger)'">{{ a.studentName }}</span>
            <span class="cls">{{ a.className }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { CONFIRM_STATUS, formatDate } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const courses = ref([])
const current = ref(null)
const roster = ref([])
const query = reactive({ page: 1, size: 10, courseId: null, confirmed: null, term: '' })

const presentCount = computed(() => roster.value.filter((a) => a.present === 1).length)

async function load() {
  loading.value = true
  try {
    const data = await api.sessionPage({
      page: query.page, size: query.size,
      courseId: query.courseId || undefined,
      confirmed: query.confirmed === null || query.confirmed === '' ? undefined : query.confirmed,
      term: query.term || undefined
    })
    rows.value = data.records
    total.value = data.total
    if (!current.value && rows.value.length) {
      openRoster(rows.value[0])
    }
  } finally {
    loading.value = false
  }
}
function search() {
  query.page = 1
  load()
}
function reset() {
  Object.assign(query, { page: 1, courseId: null, confirmed: null, term: '' })
  load()
}
function pick(row) {
  if (row) openRoster(row)
}
async function openRoster(row) {
  current.value = row
  roster.value = await api.sessionRoster(row.id)
}
async function confirmOne(row) {
  await api.sessionConfirm(row.id)
  ElMessage.success('课时已确认，计入本期结算')
  load()
}

onMounted(async () => {
  const data = await api.coursePage({ page: 1, size: 100 })
  courses.value = data.records
  load()
})
</script>

<style scoped>
.flex {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}
.roster {
  width: 360px;
  flex: 0 0 360px;
}
.roster .meta {
  font-size: 12px;
  color: var(--t3);
  margin-bottom: 10px;
}
.list {
  max-height: 520px;
  overflow-y: auto;
}
.stu {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  border-bottom: 1px solid #f1f5f3;
  font-size: 13px;
}
.stu .cls {
  margin-left: auto;
  color: var(--t3);
  font-size: 12px;
}
.box {
  width: 16px;
  height: 16px;
  border-radius: 4px;
  border: 1.5px solid var(--brand);
  background: var(--brand);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 10px;
}
.box.no {
  background: #fff;
  border-color: var(--t4);
}
</style>
