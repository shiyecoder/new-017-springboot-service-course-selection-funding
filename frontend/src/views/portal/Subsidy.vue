<template>
  <div>
    <div class="page-head">
      <div>
        <h1>减免申请</h1>
        <p>低保、建档立卡、残疾学生、特困供养四类家庭可申请课后服务费用减免，最多全额减免</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="two">
      <div class="card">
        <div class="card-head"><h2>提交申请</h2></div>
        <el-form :model="form" label-width="90px" style="padding-top: 6px">
          <el-form-item label="学生">
            <el-input :model-value="child ? `${child.name} · ${child.className}` : ''" disabled />
          </el-form-item>
          <el-form-item label="减免类型">
            <el-select v-model="form.subsidyType" style="width: 100%" placeholder="选择减免类型">
              <el-option v-for="t in types" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="减免比例">
            <el-slider v-model="form.ratio" :min="20" :max="100" :step="10" show-input />
          </el-form-item>
          <el-form-item label="有效学期">
            <el-select v-model="form.validTerm" style="width: 100%">
              <el-option v-for="t in terms" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="证明材料">
            <ImageUpload v-model="form.proofFile" biz-type="proof" tip="低保证、建档立卡证明等，jpg / png" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="submit">提交申请</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="card">
        <div class="card-head"><h2>申请记录</h2><div class="right sub-text">共 {{ rows.length }} 条</div></div>
        <el-table :data="rows" v-loading="loading" size="small">
          <el-table-column prop="subsidyType" label="类型" width="110" />
          <el-table-column label="比例" width="80" align="center">
            <template #default="{ row }"><span class="nums">{{ Number(row.ratio).toFixed(0) }}%</span></template>
          </el-table-column>
          <el-table-column prop="validTerm" label="学期" width="130" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <span class="pill" :class="AUDIT_STATUS[row.auditStatus]?.type">{{ AUDIT_STATUS[row.auditStatus]?.text }}</span>
            </template>
          </el-table-column>
          <el-table-column label="审核意见" min-width="140">
            <template #default="{ row }"><span class="sub-text">{{ row.auditRemark || '—' }}</span></template>
          </el-table-column>
          <el-table-column label="提交时间" width="160">
            <template #default="{ row }"><span class="nums">{{ formatDateTime(row.createTime) }}</span></template>
          </el-table-column>
        </el-table>
        <div v-if="!loading && !rows.length" class="empty">暂无申请记录</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import ImageUpload from '../../components/ImageUpload.vue'
import { AUDIT_STATUS, formatDateTime } from '../../utils/format'
import { childState } from '../../store/child'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const types = ref([])
const terms = ['2026 春季学期', '2025 秋季学期']
const form = reactive({ subsidyType: '', ratio: 50, proofFile: '', validTerm: '2026 春季学期' })

const child = computed(() => childState.children.find((c) => c.id === childState.childId) || null)

async function load() {
  if (!child.value) return
  loading.value = true
  try {
    rows.value = await api.subsidyByStudent(child.value.id)
  } finally {
    loading.value = false
  }
}
async function submit() {
  if (!child.value) return ElMessage.warning('请先选择孩子')
  if (!form.subsidyType) return ElMessage.warning('请选择减免类型')
  if (!form.proofFile) return ElMessage.warning('请上传证明材料')
  saving.value = true
  try {
    await api.subsidyApply({ ...form, studentId: child.value.id })
    ElMessage.success('申请已提交，教务处将在 3 个工作日内审核')
    Object.assign(form, { subsidyType: '', ratio: 50, proofFile: '', validTerm: '2026 春季学期' })
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  types.value = await api.dict('subsidy_type')
  if (types.value.length) form.subsidyType = types.value[0].value
  load()
})
</script>

<style scoped>
.two {
  display: grid;
  grid-template-columns: 420px 1fr;
  gap: 16px;
  align-items: start;
}
.empty {
  padding: 46px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
</style>
