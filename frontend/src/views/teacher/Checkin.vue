<template>
  <div>
    <div class="page-head">
      <div>
        <h1>上课点名</h1>
        <p>按课次登记出勤并确认课时；确认后的课时才计入本期经费结算，逾期未确认的不计入</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">登记一次上课</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.courseId" placeholder="全部课程" clearable>
          <el-option v-for="c in courses" :key="c.courseId" :label="c.courseName" :value="c.courseId" />
        </el-select>
        <el-select v-model="query.confirmed" placeholder="全部状态" clearable>
          <el-option label="待确认" :value="0" />
          <el-option label="已确认" :value="1" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="课程" min-width="180">
          <template #default="{ row }">
            <div style="color: var(--t1); font-weight: 500">{{ row.courseName }}</div>
            <div class="sub-text">第 {{ row.seq }} 次课</div>
          </template>
        </el-table-column>
        <el-table-column label="上课日期" width="130">
          <template #default="{ row }"><span class="nums">{{ formatDate(row.sessionDate) }}</span></template>
        </el-table-column>
        <el-table-column label="应到人数" width="110" align="center">
          <template #default="{ row }"><span class="nums">{{ row.shouldAttend || 0 }}</span></template>
        </el-table-column>
        <el-table-column label="实到人数" width="110" align="center">
          <template #default="{ row }">
            <span class="nums">{{ row.attendance === null || row.attendance === undefined ? '—' : row.attendance }}</span>
          </template>
        </el-table-column>
        <el-table-column label="点课状态" width="110" align="center">
          <template #default="{ row }">
            <span class="pill" :class="row.confirmed === 1 ? 'success' : 'warning'">
              {{ row.confirmed === 1 ? '已确认' : '待确认' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="确认时间" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.confirmTime) }}</span></template>
        </el-table-column>
        <el-table-column label="备注" min-width="150">
          <template #default="{ row }"><span class="sub-text">{{ dash(row.note) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRoster(row)">点名</el-button>
            <el-button v-if="row.confirmed !== 1" link type="success" @click="confirm(row)">确认课时</el-button>
            <span v-else class="sub-text">已完成</span>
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

    <el-dialog v-model="createDialog" title="登记一次上课" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="课程">
          <el-select v-model="form.courseId" style="width: 100%" placeholder="选择课程">
            <el-option v-for="c in courses" :key="c.courseId" :label="c.courseName" :value="c.courseId" />
          </el-select>
        </el-form-item>
        <el-form-item label="上课日期">
          <el-date-picker v-model="form.sessionDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="3" placeholder="如：调课、外出实践等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer" :title="`${session?.courseName || ''} · 第 ${session?.seq || ''} 次课点名`" size="560px">
      <div class="sub-text" style="margin-bottom: 12px">
        {{ formatDate(session?.sessionDate) }} · 应到 {{ roster.length }} 人，请逐人标记出勤
      </div>
      <el-table :data="roster" size="small">
        <el-table-column type="index" label="#" width="52" />
        <el-table-column prop="studentName" label="学生" width="110" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column label="出勤" width="110" align="center">
          <template #default="{ row }">
            <el-switch v-model="row.present" :active-value="1" :inactive-value="0" />
          </template>
        </el-table-column>
      </el-table>
      <div class="drawer-foot">
        <span class="sub-text">实到 {{ presentCount }} / {{ roster.length }} 人</span>
        <div>
          <el-button @click="drawer = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="submitCheckin">提交点名</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { dash, formatDate, formatDateTime } from '../../utils/format'
import { state } from '../../store/user'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const courses = ref([])
const query = reactive({ page: 1, size: 10, courseId: null, confirmed: null })

const createDialog = ref(false)
const form = reactive({ courseId: null, sessionDate: new Date().toISOString().slice(0, 10), note: '' })

const drawer = ref(false)
const session = ref(null)
const roster = ref([])

const presentCount = computed(() => roster.value.filter((r) => r.present === 1).length)

async function load() {
  loading.value = true
  try {
    const data = await api.sessionPage({
      page: query.page,
      size: query.size,
      courseId: query.courseId || undefined,
      confirmed: query.confirmed === null || query.confirmed === '' ? undefined : query.confirmed,
      teacherId: state.user?.id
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
  Object.assign(query, { page: 1, courseId: null, confirmed: null })
  load()
}
function openCreate() {
  const today = new Date()
  const iso = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
  Object.assign(form, { courseId: courses.value[0]?.courseId || null, sessionDate: iso, note: '' })
  createDialog.value = true
}
async function submitCreate() {
  if (!form.courseId) return ElMessage.warning('请选择课程')
  if (!form.sessionDate) return ElMessage.warning('请选择上课日期')
  await api.sessionCreate({ ...form })
  ElMessage.success('已登记，请及时点名并确认课时')
  createDialog.value = false
  load()
}
async function confirm(row) {
  await api.sessionConfirm(row.id)
  ElMessage.success('课时已确认，计入本期结算')
  load()
}
async function openRoster(row) {
  session.value = row
  drawer.value = true
  const list = await api.sessionRoster(row.id)
  roster.value = list.map((r) => ({ ...r, present: r.present === 1 || r.present === null ? 1 : 0 }))
}
async function submitCheckin() {
  saving.value = true
  try {
    await api.sessionCheckin(session.value.id, {
      items: roster.value.map((r) => ({ studentId: r.studentId, present: r.present })),
      attendance: presentCount.value
    })
    ElMessage.success('点名已提交')
    drawer.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  courses.value = await api.myCourses()
  load()
})
</script>

<style scoped>
.drawer-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}
</style>
