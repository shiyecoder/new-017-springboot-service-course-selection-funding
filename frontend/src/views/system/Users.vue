<template>
  <div>
    <div class="page-head">
      <div>
        <h1>用户管理</h1>
        <p>教务管理员、任课教师、家长三类账号统一在此维护；账号状态决定能否登录，密码由本人首次登录后自行修改</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">新建账号</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.keyword" placeholder="账号 / 姓名 / 手机号" clearable />
        <el-select v-model="query.roleCode" placeholder="全部角色" clearable>
          <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="正常" :value="1" />
          <el-option label="已禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="账号" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="32" :src="row.avatar || ''">{{ (row.realName || row.username).slice(0, 1) }}</el-avatar>
              <div>
                <div style="color: var(--t1); font-weight: 500">{{ row.realName || '—' }}</div>
                <div class="sub-text">{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="130">
          <template #default="{ row }">
            <span class="pill" :class="ROLE_LABEL[row.roleCode]?.type">{{ ROLE_LABEL[row.roleCode]?.text || row.roleCode }}</span>
          </template>
        </el-table-column>
        <el-table-column label="手机号" width="140">
          <template #default="{ row }"><span class="nums">{{ dash(row.phone) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '已禁用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.lastLoginAt) }}</span></template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }"><span class="nums">{{ formatDateTime(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="220" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openReset(row)">重置密码</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="toggle(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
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

    <el-dialog v-model="editDialog" :title="form.id ? '编辑账号' : '新建账号'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="账号">
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="登录账号，创建后不可修改" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="默认 123456" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.id" label="头像">
          <ImageUpload v-model="form.avatar" biz-type="avatar" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdDialog" title="重置密码" width="420px">
      <p style="margin: 0 0 14px">为账号 <b>{{ current?.username }}</b> 设置新密码，用户下次登录即生效。</p>
      <el-input v-model="newPwd" placeholder="新密码，留空则重置为 123456" />
      <template #footer>
        <el-button @click="pwdDialog = false">取消</el-button>
        <el-button type="primary" @click="submitReset">确定重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import ImageUpload from '../../components/ImageUpload.vue'
import { ROLE_LABEL, dash, formatDateTime } from '../../utils/format'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const roles = ref([])
const query = reactive({ page: 1, size: 10, keyword: '', roleCode: '', status: null })

const editDialog = ref(false)
const pwdDialog = ref(false)
const current = ref(null)
const newPwd = ref('')
const form = reactive({ id: null, username: '', password: '', realName: '', phone: '', roleCode: 'teacher', avatar: '' })

async function load() {
  loading.value = true
  try {
    const data = await api.userPage({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      roleCode: query.roleCode || undefined,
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
  Object.assign(query, { page: 1, keyword: '', roleCode: '', status: null })
  load()
}
function openCreate() {
  Object.assign(form, { id: null, username: '', password: '123456', realName: '', phone: '', roleCode: 'teacher', avatar: '' })
  editDialog.value = true
}
function openEdit(row) {
  Object.assign(form, {
    id: row.id, username: row.username, password: '', realName: row.realName,
    phone: row.phone, roleCode: row.roleCode, avatar: row.avatar || ''
  })
  editDialog.value = true
}
async function submit() {
  if (!form.username) return ElMessage.warning('请填写账号')
  if (!form.realName) return ElMessage.warning('请填写姓名')
  saving.value = true
  try {
    await api.userSave(
      {
        username: form.username,
        password: form.password || undefined,
        realName: form.realName,
        phone: form.phone,
        roleCode: form.roleCode,
        avatar: form.avatar
      },
      form.id
    )
    ElMessage.success('已保存')
    editDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}
function openReset(row) {
  current.value = row
  newPwd.value = ''
  pwdDialog.value = true
}
async function submitReset() {
  await api.userResetPwd(current.value.id, newPwd.value || '123456')
  ElMessage.success('密码已重置')
  pwdDialog.value = false
}
async function toggle(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  await ElMessageBox.confirm(`确认${action}账号「${row.realName || row.username}」？`, `${action}账号`, { type: 'warning' })
  await api.userToggle(row.id)
  ElMessage.success(`已${action}`)
  load()
}

onMounted(async () => {
  roles.value = await api.roleList()
  load()
})
</script>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
</style>
