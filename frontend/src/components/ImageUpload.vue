<template>
  <div class="image-upload">
    <el-upload
      :show-file-list="false"
      :http-request="doUpload"
      accept="image/*"
      :disabled="uploading"
    >
      <div class="box" :class="{ empty: !modelValue }">
        <img v-if="modelValue" :src="modelValue" alt="" />
        <div v-else class="ph">
          <el-icon><Plus /></el-icon>
          <span>上传图片</span>
        </div>
        <div v-if="uploading" class="mask">上传中…</div>
      </div>
    </el-upload>
    <div class="tip">{{ tip }}</div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getToken } from '../store/user'

// 统一上传：文件落到后端 uploads/年月/，返回相对路径直接入库
const props = defineProps({
  modelValue: { type: String, default: '' },
  bizType: { type: String, default: 'common' },
  tip: { type: String, default: '支持 jpg / png，单张不超过 20MB' }
})
const emit = defineEmits(['update:modelValue'])
const uploading = ref(false)

async function doUpload(option) {
  const fd = new FormData()
  fd.append('file', option.file)
  fd.append('bizType', props.bizType)
  uploading.value = true
  try {
    const resp = await fetch(`/api/file/upload`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${getToken()}` },
      body: fd
    })
    const body = await resp.json()
    if (body.code !== 200) {
      throw new Error(body.message || '上传失败')
    }
    emit('update:modelValue', body.data.url)
    ElMessage.success('上传成功')
  } catch (e) {
    ElMessage.error(e.message || '上传失败')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.box {
  width: 132px;
  height: 96px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  border: 1px solid var(--line);
  display: grid;
  place-items: center;
  background: #fbfdfc;
}
.box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.box.empty {
  border-style: dashed;
}
.ph {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: var(--t3);
  font-size: 12px;
}
.mask {
  position: absolute;
  inset: 0;
  background: rgba(22, 33, 30, 0.45);
  color: #fff;
  font-size: 12px;
  display: grid;
  place-items: center;
}
.tip {
  font-size: 12px;
  color: var(--t3);
  margin-top: 6px;
  line-height: 1.6;
}
</style>
