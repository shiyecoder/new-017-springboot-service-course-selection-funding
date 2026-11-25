<template>
  <div>
    <div class="page-head">
      <div>
        <h1>菜单管理</h1>
        <p>侧边栏由数据表驱动，按登录角色动态渲染；此处核对菜单结构与前端路由的对应关系</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="kpi-row">
      <div class="kpi">
        <div class="kpi-label">目录</div>
        <div class="kpi-value nums">{{ stat.dirs }}</div>
        <div class="kpi-foot">两级菜单的上一级，仅用于分组</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">菜单项</div>
        <div class="kpi-value nums">{{ stat.pages }}</div>
        <div class="kpi-foot">每一项对应一个前端路由</div>
      </div>
      <div class="kpi">
        <div class="kpi-label">隐藏项</div>
        <div class="kpi-value nums">{{ stat.hidden }}</div>
        <div class="kpi-foot">visible = 0，登录后不渲染</div>
      </div>
    </div>


    <div class="card">
      <el-table
        :data="tree"
        v-loading="loading"
        row-key="id"
        default-expand-all
        :tree-props="{ children: 'children' }"
        stripe
      >
        <el-table-column label="菜单名称" min-width="220">
          <template #default="{ row }">
            <span :class="['pill', isDir(row) ? 'info' : 'default']">
              {{ isDir(row) ? '目录' : '菜单' }}
            </span>
            <span style="margin-left: 8px">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column label="路由路径" min-width="200">
          <template #default="{ row }">
            <span class="nums sub-text">{{ dash(row.path) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="icon" label="图标标识" width="130" />
        <el-table-column label="排序" width="90" align="right">
          <template #default="{ row }"><span class="nums">{{ row.sort }}</span></template>
        </el-table-column>
        <el-table-column label="可见" width="110">
          <template #default="{ row }">
            <span :class="['pill', row.visible === 1 ? 'success' : 'default']">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card" style="margin-top: 16px">
      <h3 style="margin: 0 0 10px; font-size: 15px">配置说明</h3>
      <ul class="tips">
        <li>菜单分「目录 → 菜单」两级，目录只做分组与折叠，本身不绑定路由。</li>
        <li>角色能看到哪些菜单由「角色管理 → 分配菜单」勾选决定，家长、任课教师、教务管理员各一份。</li>
        <li>菜单项路径与前端路由表一一对应，路径缺失时侧边栏点击会回落到工作台。</li>
        <li>本页为只读的结构对照页，按约定不进侧边栏，仅教务管理员可通过 <span class="nums">/#/system/menus</span> 直接访问。</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../../api'
import { dash } from '../../utils/format'

const loading = ref(false)
const tree = ref([])

// 目录 = 有子节点的分组节点，本身不落路由；菜单 = 叶子节点，一项对应一个前端路由
const isDir = (row) => Array.isArray(row.children) && row.children.length > 0

const stat = computed(() => {
  let dirs = 0
  let pages = 0
  let hidden = 0
  const walk = (list) => {
    for (const m of list) {
      if (isDir(m)) dirs += 1
      else pages += 1
      if (m.visible !== 1) hidden += 1
      if (m.children && m.children.length) walk(m.children)
    }
  }
  walk(tree.value)
  return { dirs, pages, hidden }
})

async function load() {
  loading.value = true
  try {
    tree.value = await api.menuTree()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.kpi-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
.kpi {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 16px 18px;
}
.kpi-label {
  font-size: 13px;
  color: var(--t3);
}
.kpi-value {
  font-size: 26px;
  font-weight: 600;
  margin: 6px 0 4px;
  color: var(--t1);
}
.kpi-foot {
  font-size: 12px;
  color: var(--t3);
}
.tips {
  margin: 0;
  padding-left: 18px;
  color: var(--t3);
  font-size: 13px;
  line-height: 2;
}
</style>
