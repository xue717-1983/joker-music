<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { addFeedback, getMyFeedbacks } from '@/api/system'
import type { UserFeedback } from '@/api/interface'

const dialogVisible = ref(false)
const loading = ref(false)
const historyLoading = ref(false)
const formRef = ref<FormInstance>()
const activeTab = ref('submit')
const feedbackHistory = ref<UserFeedback[]>([])

const formData = reactive({
  content: ''
})

const rules = reactive<FormRules>({
  content: [
    { required: true, message: '请输入反馈内容', trigger: 'blur' },
    { min: 10, message: '反馈内容不能少于 10 个字符', trigger: 'blur' },
    { max: 200, message: '反馈内容不能超过 200 个字符', trigger: 'blur' },
  ]
})

// 打开对话框
const openDialog = () => {
  formData.content = '' // 清空上次输入
  formRef.value?.resetFields() // 重置校验状态
  activeTab.value = 'submit'
  dialogVisible.value = true
}

// 关闭对话框
const closeDialog = () => {
  dialogVisible.value = false
}

const loadFeedbackHistory = async () => {
  historyLoading.value = true
  try {
    const res = await getMyFeedbacks({ pageNum: 1, pageSize: 20 })
    if (res.code === 0) {
      const page = res.data as { items?: UserFeedback[] } | undefined
      feedbackHistory.value = page?.items || []
    } else {
      ElMessage.error(res.message || '获取反馈记录失败')
    }
  } catch {
    ElMessage.error('获取反馈记录失败')
  } finally {
    historyLoading.value = false
  }
}

watch(activeTab, tab => {
  if (tab === 'history') void loadFeedbackHistory()
})

const statusLabel = (status: number) => {
  if (status === 2) return '已处理'
  if (status === 1) return '处理中'
  return '待处理'
}

const statusType = (status: number) => {
  if (status === 2) return 'success'
  if (status === 1) return 'warning'
  return 'info'
}

// 提交反馈
const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const res = await addFeedback({ content: formData.content })
        if (res.code === 0) {
          ElMessage.success('反馈提交成功，感谢您的意见！')
          closeDialog()
        } else {
          ElMessage.error(res.message || '提交失败，请稍后再试')
        }
      } catch (error: any) {
        console.error('Feedback submission error:', error)
        ElMessage.error(error.message || '提交反馈时发生错误')
      } finally {
        loading.value = false
      }
    }
  })
}

// 将打开对话框的方法暴露出去
defineExpose({ openDialog })

</script>

<template>
  <el-dialog v-model="dialogVisible" title="意见反馈" width="560px" :close-on-click-modal="false" @close="closeDialog">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="提交反馈" name="submit">
        <el-form ref="formRef" :model="formData" :rules="rules" label-width="0px">
          <el-form-item prop="content">
            <el-input v-model="formData.content" type="textarea" :rows="7" placeholder="请输入您的宝贵意见或建议（10-200字）"
              maxlength="200" show-word-limit />
          </el-form-item>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="我的反馈" name="history">
        <div v-loading="historyLoading" class="min-h-48 max-h-96 overflow-y-auto">
          <div v-if="feedbackHistory.length">
            <article v-for="item in feedbackHistory" :key="item.feedbackId" class="border-b border-gray-200 py-4 last:border-b-0">
              <div class="mb-2 flex items-center justify-between gap-3">
                <el-tag :type="statusType(item.status)" size="small">{{ statusLabel(item.status) }}</el-tag>
                <span class="text-xs text-gray-500">{{ item.createTime }}</span>
              </div>
              <p class="whitespace-pre-wrap break-words text-sm">{{ item.feedback }}</p>
              <div v-if="item.adminReply" class="mt-3 border-l-2 border-primary pl-3">
                <p class="text-xs text-gray-500">管理员回复<span v-if="item.handledTime"> · {{ item.handledTime }}</span></p>
                <p class="mt-1 whitespace-pre-wrap break-words text-sm">{{ item.adminReply }}</p>
              </div>
            </article>
          </div>
          <el-empty v-else-if="!historyLoading" description="暂无反馈记录" />
        </div>
      </el-tab-pane>
    </el-tabs>
    <template #footer>
      <span class="dialog-footer">
        <el-button class="cancel-btn mr-3" @click="closeDialog">取消</el-button>
        <el-button v-if="activeTab === 'submit'" class="submit-btn" type="primary" :loading="loading" @click="handleSubmit">
          提交反馈
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<style scoped>
.dialog-footer {
  text-align: right;
}

.cancel-btn {
  width: 15%;
  border-radius: 8px;
  height: 33px;
  font-size: 14px;
}

.submit-btn {
  width: 20%;
  border-radius: 8px;
  height: 33px;
  font-size: 14px;
}

:deep(.el-textarea__inner) {
  margin-top: 6px;
  border-radius: 8px;
  resize: none;
}
</style>
