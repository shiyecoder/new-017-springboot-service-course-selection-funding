<template>
  <div>
    <div class="page-head">
      <div>
        <h1>缴费记录</h1>
        <p>家长在线缴费流水，含减免抵扣与退费金额，金额与结算表口径一致</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="学生姓名" clearable />
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="待支付" :value="0" />
          <el-option label="已支付" :value="1" />
          <el-option label="已退款" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="payNo" label="支付单号" width="180" />
        <el-table-column label="学生" min-width="140">
          <template #default="{ row }">
            <div style="color: var(--t1)">{{ row.studentName }}</div>
            <div class="sub-text">家长 {{ row.parentName }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="courseCount" label="课程数" width="90" align="right" />
        <el-table-column label="支付金额" width="130" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="减免抵扣" width="120" align="right">
          <template #default="{ row }"><span class="nums">¥{{ formatMoney(row.discountAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="退费" width="110" align="right">
          <template #default="{ row }">
            <span class="nums" :style="Number(row.refundAmount) > 0 ? 'color: var(--danger)' : ''">
              ¥{{ formatMoney(row.refundAmount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="payMethod" label="支付方式" width="120" />
        <el-table-column label="支付时间" width="160">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.payTime) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="PAYMENT_STATUS[row.status]?.type">{{ PAYMENT_STATUS[row.status]?.text }}</span>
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
import api from '../../api'
import { PAYMENT_STATUS, formatDateTime, formatMoney } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: null })

async function load() {
  loading.value = true
  try {
    const data = await api.payPage({
      page: query.page, size: query.size,
      keyword: query.keyword || undefined,
      status: query.status === null || query.status === '' ? undefined : query.status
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
  Object.assign(query, { page: 1, keyword: '', status: null })
  load()
}
onMounted(load)
</script>
