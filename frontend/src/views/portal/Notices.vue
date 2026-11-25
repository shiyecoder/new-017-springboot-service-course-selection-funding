<template>
  <div>
    <div class="page-head">
      <div>
        <h1>公告</h1>
        <p>选课时间、减免政策、调课与结算公示等重要通知都会在这里发布</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div v-loading="loading" class="list">
      <div v-for="n in rows" :key="n.id" class="item" @click="open(n)">
        <div class="left">
          <div class="date">
            <b>{{ day(n.publishAt).slice(8, 10) }}</b>
            <span>{{ day(n.publishAt).slice(0, 7) }}</span>
          </div>
        </div>
        <div class="main">
          <div class="title">{{ n.title }}</div>
          <div class="brief">{{ n.content }}</div>
          <div class="meta sub-text">
            {{ formatDateTime(n.publishAt) }} · {{ n.createByName || '教务处' }}
            <span v-if="n.targetRole" class="pill info" style="margin-left: 8px">{{ ROLE_LABEL[n.targetRole]?.text || n.targetRole }}</span>
          </div>
        </div>
        <el-icon class="arrow"><ArrowRight /></el-icon>
      </div>
      <div v-if="!loading && !rows.length" class="empty">暂无公告</div>
    </div>

    <el-dialog v-model="dialog" :title="current?.title" width="640px">
      <div class="content">{{ current?.content }}</div>
      <div class="sub-text" style="margin-top: 18px; text-align: right">
        发布时间：{{ formatDateTime(current?.publishAt) }}
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ArrowRight } from '@element-plus/icons-vue'
import api from '../../api'
import { ROLE_LABEL, formatDateTime } from '../../utils/format'

const loading = ref(false)
const rows = ref([])
const dialog = ref(false)
const current = ref(null)

function day(v) {
  return String(v || '').replace('T', ' ').slice(0, 10)
}
function open(n) {
  current.value = n
  dialog.value = true
}

async function load() {
  loading.value = true
  try {
    rows.value = await api.noticeList()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 160px;
}
.item {
  display: flex;
  gap: 18px;
  align-items: flex-start;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 16px 20px;
  cursor: pointer;
  transition: box-shadow 0.18s, transform 0.18s;
  box-shadow: var(--shadow-sm);
}
.item:hover {
  box-shadow: var(--shadow);
  transform: translateY(-1px);
}
.date {
  width: 66px;
  text-align: center;
  background: #f2f8f6;
  border-radius: 10px;
  padding: 8px 0;
}
.date b {
  display: block;
  font-size: 19px;
  color: var(--brand);
  line-height: 1.2;
}
.date span {
  font-size: 11px;
  color: var(--t3);
}
.main {
  flex: 1;
  min-width: 0;
}
.title {
  font-size: 15px;
  font-weight: 600;
  color: var(--t1);
  margin-bottom: 6px;
}
.brief {
  font-size: 13px;
  color: var(--t2);
  line-height: 1.75;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.meta {
  margin-top: 8px;
}
.arrow {
  color: var(--t3);
  margin-top: 12px;
}
.content {
  font-size: 14px;
  line-height: 2;
  color: var(--t1);
  white-space: pre-wrap;
}
.empty {
  padding: 60px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
  background: #fff;
  border: 1px dashed var(--line);
  border-radius: 12px;
}
</style>
