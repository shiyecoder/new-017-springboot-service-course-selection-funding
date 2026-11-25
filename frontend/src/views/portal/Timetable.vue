<template>
  <div>
    <div class="page-head">
      <div>
        <h1>我的课表</h1>
        <p>{{ child ? `${child.name} · ${child.className}` : '请先选择孩子' }} 本学期按周排布的上课安排；候补状态不占用课表</p>
      </div>
      <div class="right sub-text">本周共 {{ active.length }} 节课</div>
    </div>

    <div class="card">
      <div class="grid-head">
        <div class="corner">时段</div>
        <div v-for="d in days" :key="d.value" class="day">{{ d.label }}</div>
      </div>
      <div v-for="slot in slots" :key="slot" class="grid-row">
        <div class="slot">{{ slot }}</div>
        <div v-for="d in days" :key="d.value" class="cell">
          <div v-for="c in at(d.value, slot)" :key="c.id" class="lesson" :class="{ wait: c.waitNo > 0 }">
            <div class="lname">{{ c.courseName }}</div>
            <div class="lmeta">{{ c.teacherName }}</div>
            <span class="pill" :class="PAY_STATUS[c.payStatus]?.type">{{ c.waitNo > 0 ? '候补' : PAY_STATUS[c.payStatus]?.text }}</span>
          </div>
        </div>
      </div>
      <div v-if="!active.length" class="empty">本学期还没有排课，去选课大厅选择课程后会在这里显示</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../../api'
import { PAY_STATUS } from '../../utils/format'
import { childState } from '../../store/child'

const rows = ref([])
const days = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' }
]
const slots = ['15:40-16:20', '16:30-17:10']

const child = computed(() => childState.children.find((c) => c.id === childState.childId) || null)
const active = computed(() => rows.value.filter((r) => r.payStatus !== 3))

function at(weekday, slot) {
  return active.value.filter((r) => Number(r.weekday) === Number(weekday) && r.timeSlot === slot)
}

onMounted(async () => {
  if (!child.value) return
  rows.value = await api.enrollByStudent(child.value.id)
})
</script>

<style scoped>
.grid-head,
.grid-row {
  display: grid;
  grid-template-columns: 120px repeat(5, 1fr);
}
.grid-head {
  border-bottom: 1px solid var(--line);
  padding-bottom: 10px;
}
.corner,
.day {
  font-size: 13px;
  font-weight: 600;
  color: var(--t2);
  padding: 6px 4px;
}
.day {
  text-align: center;
}
.grid-row {
  border-bottom: 1px dashed var(--line);
}
.slot {
  font-size: 12px;
  color: var(--t3);
  padding: 14px 4px;
  border-right: 1px solid var(--line);
}
.cell {
  min-height: 92px;
  padding: 8px;
  border-right: 1px dashed var(--line);
}
.cell:last-child {
  border-right: none;
}
.lesson {
  background: #eef7f4;
  border-left: 3px solid var(--brand);
  border-radius: 8px;
  padding: 8px 10px;
  margin-bottom: 8px;
}
.lesson.wait {
  background: #fdf6ea;
  border-left-color: var(--accent);
}
.lname {
  font-size: 13px;
  font-weight: 600;
  color: var(--t1);
}
.lmeta {
  font-size: 12px;
  color: var(--t3);
  margin: 3px 0 6px;
}
.empty {
  padding: 46px 0;
  text-align: center;
  color: var(--t3);
  font-size: 13px;
}
</style>
