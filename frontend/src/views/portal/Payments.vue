<template>
  <div>
    <div class="page-head">
      <div>
        <h1>缴费</h1>
        <p>{{ child ? `${child.name} · ${child.className}` : '请先选择孩子' }} 的待缴费用；已审核通过的减免会自动抵扣</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="bill">
      <div class="card">
        <div class="card-head"><h2>待缴账单</h2><div class="right sub-text" v-if="bill.subsidyRatio">已享减免 {{ Number(bill.subsidyRatio).toFixed(0) }}%</div></div>
        <el-table :data="bill.items || []" v-loading="loading" @selection-change="onSelect" ref="tableRef">
          <el-table-column type="selection" width="46" />
          <el-table-column label="课程" min-width="170">
            <template #default="{ row }">
              <div style="color: var(--t1); font-weight: 500">{{ row.courseName }}</div>
              <div class="sub-text">{{ row.teacherName }} · {{ formatWeekday(row.weekday) }} {{ row.timeSlot }}</div>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="110" align="right">
            <template #default="{ row }"><span class="nums">¥{{ formatMoney(row.amount) }}</span></template>
          </el-table-column>
        </el-table>
        <div v-if="!loading && !(bill.items || []).length" class="empty">当前没有待缴费用，全部课程已结清</div>
      </div>

      <div class="card summary">
        <div class="card-head"><h2>结算</h2></div>
        <div class="line"><span>已选课程</span><b>{{ selected.length }} 门</b></div>
        <div class="line"><span>应收合计</span><b class="nums">¥{{ formatMoney(selectedTotal) }}</b></div>
        <div class="line"><span>减免抵扣</span><b class="nums" style="color: var(--accent)">-¥{{ formatMoney(selectedDiscount) }}</b></div>
        <div class="line total"><span>应付金额</span><b class="money">¥{{ formatMoney(payable) }}</b></div>
        <el-button type="primary" size="large" style="width: 100%; margin-top: 14px" :disabled="!selected.length" @click="openPay">立即支付</el-button>
        <div class="sub-text" style="margin-top: 10px; line-height: 1.7">
          支付成功后选课名额锁定；开课前申请退课，费用按原路退回。
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-head"><h2>缴费记录</h2><div class="right sub-text">共 {{ history.length }} 笔</div></div>
      <el-table :data="history" stripe>
        <el-table-column prop="payNo" label="缴费单号" width="180" />
        <el-table-column label="课程数" width="90" align="center">
          <template #default="{ row }"><span class="nums">{{ row.courseCount }}</span></template>
        </el-table-column>
        <el-table-column label="实付" width="120" align="right">
          <template #default="{ row }"><span class="money">¥{{ formatMoney(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="减免" width="110" align="right">
          <template #default="{ row }"><span class="nums">¥{{ formatMoney(row.discountAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="退款" width="110" align="right">
          <template #default="{ row }"><span class="nums">¥{{ formatMoney(row.refundAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="方式" width="110">
          <template #default="{ row }">{{ methodLabel(row.payMethod) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="PAYMENT_STATUS[row.status]?.type">{{ PAYMENT_STATUS[row.status]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.payTime) }}</span></template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="payDialog" title="确认支付" width="460px">
      <div class="paybox">
        <div class="amount">¥{{ formatMoney(payable) }}</div>
        <div class="sub-text">共 {{ selected.length }} 门课程 · {{ child?.name }}</div>
      </div>
      <el-form label-width="80px">
        <el-form-item label="支付方式">
          <el-radio-group v-model="payMethod">
            <el-radio v-for="m in methods" :key="m.value" :value="m.value" :label="m.value">{{ m.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payDialog = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="submitPay">确认支付</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { PAYMENT_STATUS, formatDateTime, formatMoney, formatWeekday } from '../../utils/format'
import { childState } from '../../store/child'

const loading = ref(false)
const paying = ref(false)
const bill = ref({})
const history = ref([])
const selected = ref([])
const payDialog = ref(false)
const payMethod = ref('wechat')
const methods = ref([])
const tableRef = ref(null)

const child = computed(() => childState.children.find((c) => c.id === childState.childId) || null)
const selectedTotal = computed(() => selected.value.reduce((s, r) => s + Number(r.amount || 0), 0))
const selectedDiscount = computed(() => {
  const ratio = Number(bill.value.subsidyRatio || 0)
  return Math.round(selectedTotal.value * ratio) / 100
})
const payable = computed(() => Math.max(selectedTotal.value - selectedDiscount.value, 0))

function methodLabel(v) {
  const hit = methods.value.find((m) => m.value === v)
  return hit ? hit.label : v || '—'
}
function onSelect(rows) {
  selected.value = rows
}

async function load() {
  if (!child.value) return
  loading.value = true
  try {
    bill.value = await api.bill(child.value.id)
    history.value = await api.payByStudent(child.value.id)
    // 默认全选待缴项：家长进来直接看到应付金额，需要部分缴费时再取消勾选
    await nextTick()
    tableRef.value?.clearSelection()
    ;(bill.value.items || []).forEach((r) => tableRef.value?.toggleRowSelection(r, true))
  } finally {
    loading.value = false
  }
}
function openPay() {
  payDialog.value = true
}
async function submitPay() {
  paying.value = true
  try {
    await api.pay({
      studentId: child.value.id,
      enrollmentIds: selected.value.map((r) => r.id),
      payMethod: payMethod.value
    })
    ElMessage.success('支付成功')
    payDialog.value = false
    load()
  } finally {
    paying.value = false
  }
}

onMounted(async () => {
  methods.value = await api.dict('pay_method')
  if (methods.value.length) payMethod.value = methods.value[0].value
  load()
})
</script>

<style scoped>
.bill {
  display: grid;
  grid-template-columns: 1fr 330px;
  gap: 16px;
  align-items: start;
  margin-bottom: 16px;
}
.summary .line {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 2px;
  font-size: 13px;
  color: var(--t2);
}
.summary .line b {
  color: var(--t1);
  font-weight: 500;
}
.summary .line.total {
  border-top: 1px solid var(--line);
  margin-top: 6px;
  padding-top: 13px;
}
.summary .line.total b {
  font-size: 20px;
  font-weight: 600;
}
.empty {
  padding: 40px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
.paybox {
  text-align: center;
  padding: 6px 0 18px;
}
.paybox .amount {
  font-size: 32px;
  font-weight: 600;
  color: var(--t1);
  margin-bottom: 6px;
}
</style>
