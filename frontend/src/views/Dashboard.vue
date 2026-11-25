<template>
  <div class="dash">
    <div class="head">
      <div>
        <h1>教务工作台</h1>
        <p>2026 春季学期 · 选课已截止，当前处于上课与课时确认阶段</p>
      </div>
      <div class="todos">
        <div class="todo" @click="$router.push('/admin/subsidies')">
          <span class="k">减免待审</span><b class="nums">{{ num.over.pendingSubsidy }}</b>
        </div>
        <div class="todo" @click="$router.push('/admin/courses')">
          <span class="k">课程待审</span><b class="nums">{{ num.over.pendingCourse }}</b>
        </div>
        <div class="todo" @click="$router.push('/admin/sessions')">
          <span class="k">课时待确认</span><b class="nums">{{ num.over.pendingSession }}</b>
        </div>
      </div>
    </div>

    <div class="metrics">
      <div class="metric">
        <div class="icon">课</div>
        <div>
          <div class="value nums">{{ num.over.courseCount }}</div>
          <div class="label">本学期开课数</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon blue">选</div>
        <div>
          <div class="value nums">{{ num.over.enrollCount }}</div>
          <div class="label">选课人次</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon orange">缴</div>
        <div>
          <div class="value nums">¥{{ formatMoney(num.over.paidAmount) }}</div>
          <div class="label">已收课时费</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon green">减</div>
        <div>
          <div class="value nums">{{ num.over.subsidyCount }}</div>
          <div class="label">减免通过人数</div>
        </div>
      </div>
    </div>

    <div class="row row-a">
      <div class="chart-card">
        <div class="card-head"><h2>按月选课人次</h2><span class="hint">单位：人次</span></div>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="card-head"><h2>各类别选课占比</h2></div>
        <div ref="categoryRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="card-head"><h2>缴费状态分布</h2></div>
        <div ref="payRef" class="chart"></div>
      </div>
    </div>

    <div class="row row-b">
      <div class="chart-card">
        <div class="card-head"><h2>每周上课节次</h2></div>
        <div ref="weekdayRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="card-head"><h2>教师已确认课时排行</h2><span class="hint">前 6 名</span></div>
        <div ref="teacherRef" class="chart"></div>
      </div>
      <div class="chart-card">
        <div class="card-head"><h2>课程名额使用率</h2><span class="hint">前 6 门</span></div>
        <div ref="capacityRef" class="chart"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import api from '../api'
import { formatMoney } from '../utils/format'

const num = reactive({ over: { courseCount: 0, enrollCount: 0, paidAmount: 0, subsidyCount: 0, pendingSubsidy: 0, pendingCourse: 0, pendingSession: 0 } })

const trendRef = ref()
const categoryRef = ref()
const payRef = ref()
const weekdayRef = ref()
const teacherRef = ref()
const capacityRef = ref()
const charts = []

const BRAND = '#2E7D6B'
const ACCENT = '#F2A03D'
const INFO = '#3B7DC4'
const PALETTE = [BRAND, ACCENT, INFO, '#9BC7B7', '#C9B183', '#B99BB0']

function use(dom, option) {
  if (!dom) return null
  const c = echarts.init(dom)
  c.setOption(option)
  charts.push(c)
  return c
}

const baseGrid = { left: 8, right: 14, top: 26, bottom: 4, containLabel: true }
const axisLabel = { color: '#7A8A84', fontSize: 11 }
const splitLine = { lineStyle: { color: '#EFF3F1' } }

const WEEK_LABEL = { 1: '周一', 2: '周二', 3: '周三', 4: '周四', 5: '周五', 6: '周六' }
const PAY_LABEL = { 0: '未缴', 1: '已缴', 2: '已减免', 3: '已退' }

async function load() {
  const [over, chartsData] = await Promise.all([api.overview(), api.charts()])
  num.over = over

  // 1) 按月选课人次
  const trend = chartsData.trend || []
  use(trendRef.value, {
    grid: baseGrid,
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: trend.map((d) => d.ym),
      axisLabel,
      axisLine: { lineStyle: { color: '#E4EAE7' } },
      axisTick: { show: false }
    },
    yAxis: { type: 'value', axisLabel, splitLine },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: trend.map((d) => d.cnt),
        itemStyle: { color: BRAND },
        lineStyle: { width: 2.4 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(46,125,107,.26)' },
            { offset: 1, color: 'rgba(46,125,107,0)' }
          ])
        }
      }
    ]
  })

  // 2) 各类别占比
  const category = chartsData.category || []
  use(categoryRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 人次（{d}%）' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#7A8A84' } },
    color: PALETTE,
    series: [
      {
        type: 'pie',
        radius: ['46%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: category.map((d) => ({ name: d.name, value: d.cnt }))
      }
    ]
  })

  // 3) 缴费状态分布
  const pay = (chartsData.payStatus || []).map((d) => ({
    name: PAY_LABEL[d.st] || `状态${d.st}`,
    value: d.cnt
  }))
  use(payRef.value, {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#7A8A84' } },
    color: [ACCENT, BRAND, INFO, '#B4C0BB'],
    series: [
      {
        type: 'pie',
        radius: ['0%', '64%'],
        center: ['50%', '44%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: pay
      }
    ]
  })

  // 4) 每周上课节次
  const weekday = chartsData.weekday || []
  use(weekdayRef.value, {
    grid: baseGrid,
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: weekday.map((d) => WEEK_LABEL[d.wd] || `周${d.wd}`),
      axisLabel,
      axisLine: { lineStyle: { color: '#E4EAE7' } },
      axisTick: { show: false }
    },
    yAxis: { type: 'value', axisLabel, splitLine },
    series: [
      {
        type: 'bar',
        barWidth: '46%',
        data: weekday.map((d) => d.cnt),
        itemStyle: { color: BRAND, borderRadius: [4, 4, 0, 0] }
      }
    ]
  })

  // 5) 教师课时排行
  const teachers = (chartsData.teacherLessons || []).slice(0, 6).reverse()
  use(teacherRef.value, {
    grid: { left: 8, right: 30, top: 10, bottom: 4, containLabel: true },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', axisLabel, splitLine },
    yAxis: {
      type: 'category',
      data: teachers.map((d) => d.name),
      axisLabel,
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [
      {
        type: 'bar',
        barWidth: 12,
        data: teachers.map((d) => d.lessons),
        itemStyle: { color: INFO, borderRadius: [0, 6, 6, 0] },
        label: { show: true, position: 'right', fontSize: 11, color: '#7A8A84', formatter: '{c}h' }
      }
    ]
  })

  // 6) 名额使用率
  const caps = (chartsData.capacity || []).slice(0, 6).reverse()
  use(capacityRef.value, {
    grid: { left: 8, right: 20, top: 10, bottom: 4, containLabel: true },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', max: 100, axisLabel: { ...axisLabel, formatter: '{value}%' }, splitLine },
    yAxis: {
      type: 'category',
      data: caps.map((d) => (d.name || '').slice(0, 8)),
      axisLabel,
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [
      {
        type: 'bar',
        barWidth: 12,
        data: caps.map((d) => Math.round((d.filled / d.cap) * 100)),
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: (p) => (p.value >= 95 ? '#CF4B45' : p.value >= 80 ? ACCENT : BRAND)
        }
      }
    ]
  })
}

function resize() {
  charts.forEach((c) => c.resize())
}

onMounted(async () => {
  try {
    await load()
  } catch (e) {
    /* 错误已提示 */
  }
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  charts.forEach((c) => c.dispose())
})
</script>

<style scoped>
.dash {
  display: grid;
  grid-template-rows: auto 82px 1fr 1fr;
  gap: 14px;
  height: calc(100vh - 96px);
  min-height: 560px;
}
.head {
  display: flex;
  align-items: flex-end;
}
.head h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--t1);
}
.head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--t3);
}
.todos {
  margin-left: auto;
  display: flex;
  gap: 10px;
}
.todo {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 32px;
  padding: 0 12px;
  border-radius: 16px;
  background: #fff;
  box-shadow: var(--shadow);
  font-size: 12px;
  color: var(--t3);
  cursor: pointer;
}
.todo:hover {
  color: var(--brand);
}
.todo b {
  color: var(--accent);
  font-size: 14px;
}
.row {
  display: grid;
  gap: 14px;
  min-height: 0;
}
.row-a {
  grid-template-columns: 1.5fr 1fr 1fr;
}
.row-b {
  grid-template-columns: 1fr 1fr 1fr;
}
.chart-card {
  background: #fff;
  border-radius: 10px;
  box-shadow: var(--shadow);
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.chart-card .card-head {
  margin-bottom: 4px;
}
.chart-card h2 {
  font-size: 14px;
}
.hint {
  margin-left: auto;
  font-size: 12px;
  color: var(--t3);
  font-weight: 400;
}
.chart {
  flex: 1;
  min-height: 0;
}
</style>
