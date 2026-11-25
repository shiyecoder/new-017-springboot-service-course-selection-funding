<template>
  <div>
    <div class="page-head">
      <div>
        <h1>角色管理</h1>
        <p>系统内置三类角色，权限由「可见菜单」决定；勾选保存后，该角色下次登录即按新菜单渲染侧边栏</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate">新建角色</el-button>
      </div>
    </div>

    <div class="grid">
      <div class="card">
        <div class="card-head">
          <h2>角色列表</h2>
          <div class="right sub-text">共 {{ roles.length }} 个</div>
        </div>
        <el-table :data="roles" v-loading="loading" highlight-current-row @current-change="pick">
          <el-table-column label="角色" min-width="150">
            <template #default="{ row }">
              <div style="color: var(--t1); font-weight: 500">{{ row.name }}</div>
              <div class="sub-text">{{ row.code }}</div>
            </template>
          </el-table-column>
          <el-table-column label="说明" min-width="180">
            <template #default="{ row }"><span class="sub-text">{{ dash(row.remark) }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click.stop="openEdit(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-head">
          <h2>菜单权限{{ current ? ' · ' + current.name : '' }}</h2>
          <div class="right">
            <el-button size="small" @click="checkAll(true)">全选</el-button>
            <el-button size="small" @click="checkAll(false)">清空</el-button>
            <el-button size="small" type="primary" :disabled="!current" @click="saveMenus">保存</el-button>
          </div>
        </div>
        <div v-if="!current" class="empty">请先在左侧选择一个角色</div>
        <el-tree
          v-else
          ref="treeRef"
          :data="menus"
          node-key="id"
          show-checkbox
          default-expand-all
          :props="{ label: 'name', children: 'children' }"
          class="tree"
        />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑角色' : '新建角色'" width="480px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="角色编码">
          <el-input v-model="form.code" :disabled="!!form.id" placeholder="英文小写，如 assistant" />
        </el-form-item>
        <el-form-item label="角色名称">
          <el-input v-model="form.name" placeholder="如 教务助理" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="该角色的职责范围" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'
import { dash } from '../../utils/format'

const loading = ref(false)
const roles = ref([])
const menus = ref([])
const current = ref(null)
const treeRef = ref(null)
const dialog = ref(false)
const form = reactive({ id: null, code: '', name: '', remark: '' })

async function load() {
  loading.value = true
  try {
    roles.value = await api.roleList()
  } finally {
    loading.value = false
  }
}

async function pick(row) {
  if (!row) return
  current.value = row
  await nextTick()
  treeRef.value?.setCheckedKeys(row.menuIds || [], false)
}

function checkAll(on) {
  if (!treeRef.value) return
  treeRef.value.setCheckedKeys(on ? allIds(menus.value) : [], false)
}
function allIds(list) {
  const out = []
  for (const n of list || []) {
    out.push(n.id)
    out.push(...allIds(n.children))
  }
  return out
}

async function saveMenus() {
  const checked = treeRef.value.getCheckedKeys()
  const half = treeRef.value.getHalfCheckedKeys()
  await api.roleMenus(current.value.id, [...checked, ...half])
  ElMessage.success('菜单权限已保存')
  load()
}

function openCreate() {
  Object.assign(form, { id: null, code: '', name: '', remark: '' })
  dialog.value = true
}
function openEdit(row) {
  Object.assign(form, { id: row.id, code: row.code, name: row.name, remark: row.remark || '' })
  dialog.value = true
}
async function submit() {
  if (!form.code || !form.name) return ElMessage.warning('请填写角色编码与名称')
  await api.roleSave({ ...form })
  ElMessage.success('已保存')
  dialog.value = false
  load()
}

onMounted(async () => {
  menus.value = await api.menuAssignable()
  await load()
  if (roles.value.length) pick(roles.value[0])
})
</script>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  gap: 16px;
  align-items: start;
}
.tree {
  padding: 4px 2px 8px;
}
.empty {
  padding: 60px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
</style>
