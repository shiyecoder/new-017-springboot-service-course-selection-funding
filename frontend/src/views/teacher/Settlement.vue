<template>
  <div>
    <div class="page-head">
      <div>
        <h1>课时与结算</h1>
        <p>结算由教务处按学期统一生成：已确认课时 × 课时单价，发放后状态变为「已发放」</p>
      </div>
      <div class="right">
        <el-select v-model="term" style="width: 180px" @change="load">
          <el-option v-for="t in terms" :key="t" :label="t" :value="t" />
        </el-select>
      </div>
    </div>

    <div class="metrics">
      <div class="metric">
        <div class="icon"><el-icon><Tickets /></el-icon></div>
        <div>
          <div class="value">{{ rows.length }}</div>
          <div class="label">结算条数</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon green"><el-icon><Calendar /></el-icon></div>
        <div>
          <div class="value">{{ totalLessons }}</div>
          <div class="label">累计课时</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon blue"><el-icon><Wallet /></el-icon></div>
        <div>
          <div class="value"><span style="font-size: 15px">¥</span>{{ formatMoney(totalAmount) }}</div>
          <div class="label">结算总额</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon orange"><el-icon><CircleCheck /></el-icon></div>
        <div>
          <div class="value">{{ issuedCount }}</div>
          <div class="label">已发放</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <h2>{{ term }} 结算明细</h2>
        <div class="right sub-text">数据来源：已确认课时的上课记录</div>
      </div>
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="settleNo" label="结算单号" width="170" />
        <el-table-column prop="courseName" label="课程" min-width="170" />
        <el-table-column prop="category" label="类别" width="110" />
        <el-table-column label="课时" width="90" align="center">
          <template #default="{ row }"><span class="nums">{{ row.actualLessons }}</span></template>
        </el-table-column>
        <el-table-column label="单价" width="110" align="right">
          <template #default="{ row }"><span class="nums">¥{{ formatMoney(row.unitFee) }}</span></template>
        </el-table-column>
        <el-table-column label="合计金额" width="130" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.totalAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <span class="pill" :class="SETTLE_STATUS[row.status]?.type">{{ SETTLE_STATUS[row.status]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="生成时间" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.createTime) }}</span></template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && !rows.length" class="empty">该学期尚未生成结算，请联系教务处</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Calendar, CircleCheck, Tickets, Wallet } from '@element-plus/icons-vue'
import api from '../../api'
import { SETTLE_STATUS, formatDateTime, formatMoney } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const term = ref('2026 春季学期')
const terms = ['2026 春季学期', '2025 秋季学期']

const totalLessons = computed(() => rows.value.reduce((s, r) => s + (r.actualLessons || 0), 0))
const totalAmount = computed(() => rows.value.reduce((s, r) => s + Number(r.totalAmount || 0), 0))
const issuedCount = computed(() => rows.value.filter((r) => r.status === 1).length)

async function load() {
  loading.value = true
  try {
    rows.value = await api.settlementList({ term: term.value })
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.empty {
  padding: 40px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
</style>
