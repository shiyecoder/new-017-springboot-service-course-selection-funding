<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学生档案</h1>
        <p>选课、点名、减免都以学生为主体；有有效选课记录的学生不能直接删除</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">+ 新增学生</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="姓名 / 学号" clearable />
        <el-select v-model="query.grade" placeholder="全部年级" clearable>
          <el-option v-for="g in grades" :key="g.value" :label="g.label" :value="g.value" />
        </el-select>
        <el-input v-model="query.className" placeholder="行政班，如 三年级(2)班" clearable />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column prop="gender" label="性别" width="80" align="center" />
        <el-table-column prop="grade" label="年级" width="100" />
        <el-table-column prop="className" label="行政班" width="140" />
        <el-table-column prop="parentName" label="家长" width="120" />
        <el-table-column prop="parentPhone" label="联系电话" width="140" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'success' : 'default'">
              {{ row.status === 1 ? '在读' : '离校' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="建档时间" width="160">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑学生' : '新增学生'" width="520px">
      <el-form :model="form" label-width="92px">
        <el-form-item label="姓名" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender">
            <el-radio label="女" />
            <el-radio label="男" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="年级" required>
          <el-select v-model="form.grade" style="width: 200px">
            <el-option v-for="g in grades" :key="g.value" :label="g.label" :value="g.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="行政班" required>
          <el-input v-model="form.className" placeholder="如 三年级(2)班" />
        </el-form-item>
        <el-form-item label="家长账号">
          <el-select v-model="form.parentId" filterable style="width: 240px" placeholder="选择家长账号">
            <el-option v-for="p in parents" :key="p.id" :label="`${p.realName}（${p.username}）`" :value="p.id" />
          </el-select>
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
import { formatDateTime } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const grades = ref([])
const parents = ref([])
const dialog = ref(false)
const query = reactive({ page: 1, size: 10, keyword: '', grade: '', className: '' })
const form = reactive({ id: null, name: '', gender: '女', grade: '三年级', className: '', parentId: null })

async function load() {
  loading.value = true
  try {
    const data = await api.studentPage({
      page: query.page, size: query.size,
      keyword: query.keyword || undefined,
      grade: query.grade || undefined,
      className: query.className || undefined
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
  Object.assign(query, { page: 1, keyword: '', grade: '', className: '' })
  load()
}
function openCreate() {
  Object.assign(form, { id: null, name: '', gender: '女', grade: '三年级', className: '', parentId: null })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, {
    id: row.id, name: row.name, gender: row.gender, grade: row.grade,
    className: row.className, parentId: row.parentId
  })
  dialog.value = true
}
async function save() {
  if (!form.name || !form.className) {
    ElMessage.warning('请填写姓名与行政班')
    return
  }
  await api.studentSave(form, form.id)
  ElMessage.success('已保存')
  dialog.value = false
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除学生「${row.name}」？`, '删除确认', { type: 'warning' })
  await api.studentDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  grades.value = (await api.dict('grade')).map((d) => ({ label: d.label, value: d.value }))
  const users = await api.userPage({ page: 1, size: 100, roleCode: 'parent' })
  parents.value = users.records
  load()
})
</script>
