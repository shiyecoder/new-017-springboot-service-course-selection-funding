<template>
  <div>
    <div class="page-head">
      <div>
        <h1>公告管理</h1>
        <p>发布选课通知、经费说明与调课安排；target_role 为空表示面向全体</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">+ 新建公告</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="标题关键词" clearable />
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下线" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="title" label="标题" min-width="280" />
        <el-table-column label="发布对象" width="120">
          <template #default="{ row }">
            {{ row.targetRole ? (ROLE_LABEL[row.targetRole]?.text || row.targetRole) : '全体' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="NOTICE_STATUS[row.publishStatus]?.type">
              {{ NOTICE_STATUS[row.publishStatus]?.text }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createByName" label="发布人" width="110" />
        <el-table-column label="发布时间" width="160">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.publishAt) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.publishStatus !== 1" link type="success" @click="setStatus(row, 1)">发布</el-button>
            <el-button v-else link type="warning" @click="setStatus(row, 2)">下线</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑公告' : '新建公告'" width="640px">
      <el-form :model="form" label-width="92px">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="发布对象">
          <el-select v-model="form.targetRole" style="width: 200px" clearable placeholder="全体">
            <el-option label="全体" value="" />
            <el-option label="仅家长" value="parent" />
            <el-option label="仅教师" value="teacher" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :label="0">草稿</el-radio>
            <el-radio :label="1">立即发布</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="6" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { NOTICE_STATUS, ROLE_LABEL, formatDateTime } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const dialog = ref(false)
const query = reactive({ page: 1, size: 10, keyword: '', status: null })
const form = reactive({ id: null, title: '', content: '', targetRole: '', publishStatus: 1 })

async function load() {
  loading.value = true
  try {
    const data = await api.noticePage({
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
function openCreate() {
  Object.assign(form, { id: null, title: '', content: '', targetRole: '', publishStatus: 1 })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, {
    id: row.id, title: row.title, content: row.content,
    targetRole: row.targetRole || '', publishStatus: row.publishStatus
  })
  dialog.value = true
}
async function save() {
  if (!form.title || !form.content) {
    ElMessage.warning('请填写标题与正文')
    return
  }
  await api.noticeSave({ ...form, targetRole: form.targetRole || null }, form.id)
  ElMessage.success('已保存')
  dialog.value = false
  load()
}
async function setStatus(row, status) {
  await api.noticeStatus(row.id, status)
  ElMessage.success(status === 1 ? '已发布' : '已下线')
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除确认', { type: 'warning' })
  await api.noticeDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
