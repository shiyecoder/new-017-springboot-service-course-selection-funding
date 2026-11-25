<template>
  <div>
    <div class="page-head">
      <div>
        <h1>我的工作台</h1>
        <p>{{ termLabel }} · 我的授课、课时确认与本期结算一览</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="metrics">
      <div class="metric">
        <div class="icon"><el-icon><Notebook /></el-icon></div>
        <div>
          <div class="value">{{ data.courseCount || 0 }}</div>
          <div class="label">在授课程</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon orange"><el-icon><User /></el-icon></div>
        <div>
          <div class="value">{{ data.studentCount || 0 }}</div>
          <div class="label">在册学生</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon green"><el-icon><Calendar /></el-icon></div>
        <div>
          <div class="value">{{ data.confirmedLessons || 0 }}</div>
          <div class="label">已确认课时</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon blue"><el-icon><Wallet /></el-icon></div>
        <div>
          <div class="value"><span style="font-size: 15px">¥</span>{{ formatMoney(data.settleAmount) }}</div>
          <div class="label">本期结算金额</div>
        </div>
      </div>
    </div>

    <div class="two">
      <div class="card">
        <div class="card-head">
          <h2>课程课时进度</h2>
          <div class="right sub-text">已确认 / 总课时</div>
        </div>
        <el-table :data="data.progress || []" v-loading="loading">
          <el-table-column prop="courseName" label="课程" min-width="170" />
          <el-table-column label="进度" min-width="200">
            <template #default="{ row }">
              <div class="bar">
                <i :style="{ width: pct(row) + '%' }" :class="{ full: pct(row) >= 100 }"></i>
              </div>
              <div class="sub-text" style="margin-top: 4px">
                {{ row.confirmedLessons || 0 }} / {{ row.totalLessons || 0 }} 课时 · 已排课 {{ row.heldLessons || 0 }} 次
              </div>
            </template>
          </el-table-column>
          <el-table-column label="剩余" width="90" align="right">
            <template #default="{ row }"><span class="nums">{{ Math.max((row.totalLessons || 0) - (row.confirmedLessons || 0), 0) }}</span></template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-head">
          <h2>待确认课时</h2>
          <div class="right sub-text">共 {{ (data.pendingSessions || []).length }} 条</div>
        </div>
        <div v-if="!(data.pendingSessions || []).length" class="empty">本期课时已全部确认，辛苦了</div>
        <div v-for="s in data.pendingSessions || []" :key="s.id" class="pend">
          <div>
            <div class="pend-title">{{ s.courseName }} · 第 {{ s.seq }} 次</div>
            <div class="sub-text">{{ formatDate(s.sessionDate) }} · 应到 {{ s.shouldAttend || 0 }} 人</div>
          </div>
          <el-button size="small" type="primary" @click="confirm(s)">确认课时</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Calendar, Notebook, User, Wallet } from '@element-plus/icons-vue'
import api from '../../api'
import { formatDate, formatMoney } from '../../utils/format'

const loading = ref(false)
const data = ref({})
const termLabel = '2026 春季学期'

function pct(row) {
  const total = Number(row.totalLessons || 0)
  if (!total) return 0
  return Math.min(Math.round(((row.confirmedLessons || 0) / total) * 100), 100)
}

async function load() {
  loading.value = true
  try {
    data.value = await api.teacherStats()
  } finally {
    loading.value = false
  }
}
async function confirm(s) {
  await api.sessionConfirm(s.id)
  ElMessage.success('课时已确认，将计入本期结算')
  load()
}

onMounted(load)
</script>

<style scoped>
.two {
  display: grid;
  grid-template-columns: 1.45fr 1fr;
  gap: 16px;
  align-items: start;
}
.pend {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 2px;
  border-bottom: 1px dashed var(--line);
}
.pend:last-child {
  border-bottom: none;
}
.pend-title {
  font-size: 13px;
  color: var(--t1);
  font-weight: 500;
  margin-bottom: 3px;
}
.empty {
  padding: 46px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
</style>
