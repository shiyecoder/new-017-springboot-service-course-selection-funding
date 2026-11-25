<template>
  <div>
    <div class="page-head">
      <div>
        <h1>操作日志</h1>
        <p>记录关键业务动作（选课、退课、审核、缴费、结算等），用于回溯谁在什么时间改了什么</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.module" placeholder="全部模块" clearable>
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-input v-model="query.keyword" placeholder="操作人 / 动作关键字" clearable class="grow" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="时间" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作人" width="120">
          <template #default="{ row }">{{ dash(row.operatorName) }}</template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="120" />
        <el-table-column prop="action" label="动作" width="140" />
        <el-table-column label="请求" min-width="240">
          <template #default="{ row }">
            <span class="pill default" style="margin-right: 8px">{{ row.requestMethod }}</span>
            <span class="sub-text">{{ row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="90" align="right">
          <template #default="{ row }"><span class="nums">{{ row.costMs }} ms</span></template>
        </el-table-column>
        <el-table-column label="IP" width="140">
          <template #default="{ row }"><span class="nums">{{ dash(row.ip) }}</span></template>
        </el-table-column>
        <el-table-column label="参数" min-width="200">
          <template #default="{ row }">
            <span class="sub-text ellipsis" :title="row.params">{{ dash(row.params) }}</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[15, 30, 50]"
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
import { dash, formatDateTime } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 15, module: '', keyword: '' })
const modules = ['用户管理', '角色管理', '课程管理', '选课管理', '上课与考勤', '减免审核', '缴费', '经费结算', '公告管理', '学生档案', '个人中心']

async function load() {
  loading.value = true
  try {
    const data = await api.logPage({
      page: query.page,
      size: query.size,
      module: query.module || undefined,
      keyword: query.keyword || undefined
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
  Object.assign(query, { page: 1, module: '', keyword: '' })
  load()
}

onMounted(load)
</script>

<style scoped>
.ellipsis {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}
</style>
