<template>
  <div class="vision-return-page">
    <div class="page-header">
      <h1 class="neon-title"><el-icon><Camera /></el-icon> GPT-4o Vision 封面识别归还</h1>
      <p class="mono-label">MULTIMODAL_VISION :: COVER_RECOGNITION</p>
    </div>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card class="upload-card">
          <template #header>
            <span>上传封面图片</span>
          </template>

          <el-form :model="form" label-width="100px">
            <el-form-item label="归还账号">
              <el-tag type="info">{{ auth.state.username }}（UID {{ auth.state.userId }}）</el-tag>
            </el-form-item>

            <el-form-item label="封面图片">
              <el-upload
                class="upload-demo"
                drag
                :auto-upload="false"
                :on-change="handleFileChange"
                :file-list="fileList"
                :limit="1"
                accept="image/*"
                list-type="picture"
              >
                <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
                <div class="el-upload__text">
                  拖拽图片到此处 或 <em>点击上传</em>
                </div>
                <template #tip>
                  <div class="el-upload__tip">
                    支持 JPG/PNG 格式，确保书名清晰可见
                  </div>
                </template>
              </el-upload>
            </el-form-item>

            <el-form-item>
              <el-button
                type="primary"
                size="large"
                @click="handleRecognize"
                :loading="recognizing"
                :disabled="!imageFile"
                style="width: 100%;"
              >
                <el-icon><MagicStick /></el-icon>
                识别并归还
              </el-button>
            </el-form-item>
          </el-form>

          <el-divider />

          <div class="usage-steps">
            <h4>使用步骤</h4>
            <el-steps direction="vertical" :active="currentStep">
              <el-step title="拍摄封面" description="确保书名清晰可见" />
              <el-step title="上传图片" description="支持 JPG/PNG 格式" />
              <el-step title="AI识别" description="GPT-4o Vision 自动识别" />
              <el-step title="完成归还" description="更新借阅记录" />
            </el-steps>
          </div>

          <el-divider />

          <div class="tech-info">
            <h4>技术实现</h4>
            <el-tag class="tech-tag">GPT-4o Vision API</el-tag>
            <el-tag class="tech-tag" type="success">OCR + 语义解析</el-tag>
            <el-tag class="tech-tag" type="warning">模糊匹配算法</el-tag>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <!-- 图片预览 -->
        <el-card class="preview-card" v-if="previewUrl">
          <template #header>
            <span>封面预览</span>
          </template>
          <div class="image-preview">
            <el-image :src="previewUrl" fit="contain" />
          </div>
        </el-card>

        <!-- 识别结果 -->
        <el-card class="result-card" v-if="recognitionResult">
          <template #header>
            <div class="result-header">
              <span>识别结果</span>
              <el-tag :type="recognitionResult.success ? 'success' : 'danger'">
                {{ recognitionResult.success ? '识别成功' : '识别失败' }}
              </el-tag>
            </div>
          </template>

          <el-descriptions :column="1" border>
            <el-descriptions-item label="识别书名">
              <strong>{{ recognitionResult.title }}</strong>
            </el-descriptions-item>
            <el-descriptions-item label="作者">
              {{ recognitionResult.author || '未识别' }}
            </el-descriptions-item>
            <el-descriptions-item label="置信度">
              <el-tag :type="getConfidenceType(recognitionResult.confidence)">
                {{ recognitionResult.confidence }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="匹配图书">
              {{ recognitionResult.matchedTitle || recognitionResult.matched_title || '无匹配' }}
            </el-descriptions-item>
            <el-descriptions-item label="处理状态">
              <el-alert
                :title="recognitionResult.message"
                :type="recognitionResult.success ? 'success' : 'warning'"
                :closable="false"
              />
            </el-descriptions-item>
          </el-descriptions>

          <el-divider />

          <el-alert
            title="多模态AI说明"
            type="info"
            :closable="false"
          >
            系统使用 GPT-4o Vision 模型识别图书封面上的文字信息，然后在数据库中匹配对应图书并完成归还操作。这展示了视觉识别与文本数据库的跨模态匹配能力。
          </el-alert>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Camera, UploadFilled, MagicStick } from '@element-plus/icons-vue'
import { coverReturn } from '@/api'
import { ElMessage } from 'element-plus'
import auth from '@/store/auth'

const imageFile = ref(null)
const fileList = ref([])
const previewUrl = ref('')
const recognizing = ref(false)
const recognitionResult = ref(null)
const currentStep = ref(0)

const handleFileChange = (file) => {
  imageFile.value = file.raw
  previewUrl.value = URL.createObjectURL(file.raw)
  fileList.value = [file]
  currentStep.value = 1
}

const handleRecognize = async () => {
  if (!imageFile.value) {
    ElMessage.warning('请先上传封面图片')
    return
  }

  recognizing.value = true
  currentStep.value = 2

  try {
    const { data } = await coverReturn(auth.state.userId, imageFile.value)
    recognitionResult.value = {
      ...data,
      success: true
    }
    currentStep.value = 4
    ElMessage.success('识别成功！')
  } catch (error) {
    recognitionResult.value = {
      title: '识别失败',
      message: error.response?.data?.detail || error.message,
      success: false
    }
    currentStep.value = 2
    ElMessage.error('识别失败：' + error.message)
  } finally {
    recognizing.value = false
  }
}

const getConfidenceType = (confidence) => {
  if (confidence === 'high' || confidence === '高') return 'success'
  if (confidence === 'medium' || confidence === '中') return 'warning'
  return 'danger'
}
</script>

<style scoped>
.vision-return-page {
  padding: 30px;
}

.page-header {
  text-align: center;
  margin-bottom: 30px;
}

.page-header h1 {
  font-size: 32px;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.page-header p {
  font-size: 16px;
}

.upload-card, .preview-card, .result-card {
  margin-bottom: 20px;
}

.upload-demo {
  width: 100%;
}

.image-preview {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
}

.image-preview .el-image {
  max-width: 100%;
  max-height: 400px;
}

.usage-steps h4, .tech-info h4 {
  margin-bottom: 15px;
  color: var(--neon-cyan);
}

.tech-tag {
  margin-right: 10px;
  margin-bottom: 10px;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.result-card {
  animation: fadeIn 0.5s;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>
