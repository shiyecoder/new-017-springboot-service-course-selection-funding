<template>
  <div>
    <div class="page-head">
      <div>
        <h1>我的选课</h1>
        <p>{{ child ? `${child.name} · ${child.className}` : '请先选择孩子' }} 本学期已选课程与缴费状态；未缴费名额在截止后会被释放</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="$router.push('/portal/courses')">去选课</el-button>
      </div>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="课程" min-width="200">
          <template #default="{ row }">
            <div style="color: var(--t1); font-weight: 500">{{ row.courseName }}</div>
            <div class="sub-text">{{ row.teacherName }} · {{ formatWeekday(row.weekday) }} {{ row.timeSlot }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="enrollNo" label="选课单号" width="170" />
        <el-table-column label="金额" width="120" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="150" align="center">
          <template #default="{ row }">
            <span v-if="row.waitNo > 0" class="pill warning">候补第 {{ row.waitNo }} 位</span>
            <span v-else class="pill" :class="PAY_STATUS[row.payStatus]?.type">{{ PAY_STATUS[row.payStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="选课时间" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.enrollTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="right">
          <template #default="{ row }">
            <el-button v-if="row.payStatus === 0 && row.waitNo === 0" link type="primary" @click="goPay">去缴费</el-button>
            <el-button v-if="row.payStatus !== 3" link type="danger" @click="cancel(row)">退课</el-button>
            <span v-else class="sub-text">已退课</span>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && !rows.length" class="empty">还没有选课记录，去选课大厅看看吧</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { PAY_STATUS, formatDateTime, formatMoney, formatWeekday } from '../../utils/format'
import { childState } from '../../store/child'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const child = computed(() => childState.children.find((c) => c.id === childState.childId) || null)

async function load() {
  if (!child.value) return
  loading.value = true
  try {
    rows.value = await api.enrollByStudent(child.value.id)
  } finally {
    loading.value = false
  }
}
function goPay() {
  router.push('/portal/payments')
}
async function cancel(row) {
  await ElMessageBox.confirm(`确认退掉「${row.courseName}」？已缴费用将原路退回。`, '退课确认', { type: 'warning' })
  await api.cancelEnroll(row.id)
  ElMessage.success('已退课')
  load()
}

onMounted(load)
</script>

<style scoped>
.empty {
  padding: 60px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
</style>
