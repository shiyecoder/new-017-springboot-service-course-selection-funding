<template>
  <div>
    <div class="page-head">
      <div>
        <h1>减免审核</h1>
        <p>低保、建档立卡等政策减免申请；审核通过后按比例抵扣该学生的缴费金额</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="学生姓名" clearable />
        <el-select v-model="query.type" placeholder="全部类型" clearable>
          <el-option v-for="t in types" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="待审" :value="0" />
          <el-option label="通过" :value="1" />
          <el-option label="驳回" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="学生" min-width="150">
          <template #default="{ row }">
            <div style="color: var(--t1); font-weight: 500">{{ row.studentName }}</div>
            <div class="sub-text">{{ row.className }} · 家长 {{ row.parentName }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="subsidyType" label="减免类型" width="120" />
        <el-table-column label="减免比例" width="110" align="center">
          <template #default="{ row }"><span class="nums">{{ Number(row.ratio).toFixed(0) }}%</span></template>
        </el-table-column>
        <el-table-column label="涉及金额" width="120" align="right">
          <template #default="{ row }">
            <span class="money">¥{{ formatMoney((row.amountInvolved * row.ratio) / 100) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="证明材料" width="110" align="center">
          <template #default="{ row }">
            <el-button v-if="row.proofFile" link type="primary" @click="viewProof(row)">查看</el-button>
            <span v-else class="sub-text">未上传</span>
          </template>
        </el-table-column>
        <el-table-column prop="validTerm" label="有效学期" width="130" />
        <el-table-column label="申请时间" width="160">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <span class="pill" :class="AUDIT_STATUS[row.auditStatus]?.type">{{ AUDIT_STATUS[row.auditStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="审核意见" min-width="160">
          <template #default="{ row }"><span class="sub-text">{{ row.auditRemark || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="right">
          <template #default="{ row }">
            <template v-if="row.auditStatus === 0">
              <el-button link type="primary" @click="openAudit(row, true)">通过</el-button>
              <el-button link type="danger" @click="openAudit(row, false)">驳回</el-button>
            </template>
            <span v-else class="sub-text">已处理</span>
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

    <el-dialog v-model="auditDialog" :title="pass ? '通过减免申请' : '驳回减免申请'" width="480px">
      <p style="margin: 0 0 12px">
        {{ row?.studentName }} · {{ row?.subsidyType }} · 减免 {{ Number(row?.ratio || 0).toFixed(0) }}%
      </p>
      <el-input v-model="remark" type="textarea" :rows="3" :placeholder="pass ? '审核意见（可选）' : '请填写驳回原因'" />
      <template #footer>
        <el-button @click="auditDialog = false">取消</el-button>
        <el-button :type="pass ? 'primary' : 'danger'" @click="submitAudit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="proofDialog" title="证明材料" width="640px">
      <img v-if="proofUrl" :src="proofUrl" style="width: 100%; border-radius: 8px" alt="" />
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { AUDIT_STATUS, formatDateTime, formatMoney } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const types = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', type: '', status: null })

const auditDialog = ref(false)
const proofDialog = ref(false)
const proofUrl = ref('')
const row = ref(null)
const pass = ref(true)
const remark = ref('')

async function load() {
  loading.value = true
  try {
    const data = await api.subsidyPage({
      page: query.page, size: query.size,
      keyword: query.keyword || undefined,
      type: query.type || undefined,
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
  Object.assign(query, { page: 1, keyword: '', type: '', status: null })
  load()
}
function openAudit(r, ok) {
  row.value = r
  pass.value = ok
  remark.value = ok ? '材料齐全，按政策减免' : ''
  auditDialog.value = true
}
async function submitAudit() {
  if (!pass.value && !remark.value) {
    ElMessage.warning('驳回请填写原因')
    return
  }
  await api.subsidyAudit(row.value.id, pass.value, remark.value)
  ElMessage.success(pass.value ? '已通过，缴费时自动抵扣' : '已驳回')
  auditDialog.value = false
  load()
}
function viewProof(r) {
  proofUrl.value = r.proofFile
  proofDialog.value = true
}

onMounted(async () => {
  types.value = (await api.dict('subsidy_type')).map((d) => ({ label: d.label, value: d.value }))
  load()
})
</script>
