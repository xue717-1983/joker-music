<script setup lang="ts">
import { reactive, ref } from "vue";
import { useFeedback } from "./utils/hook";
import { PureTableBar } from "@/components/RePureTableBar";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { handleFeedback } from "@/api/system";
import { message } from "@/utils/message";

import Delete from "@iconify-icons/ep/delete";
import Refresh from "@iconify-icons/ep/refresh";

defineOptions({
  name: "FeedbackManagement"
});

const formRef = ref();
const tableRef = ref();
const handleDialogVisible = ref(false);
const handleLoading = ref(false);
const activeFeedback = ref<any>(null);
const handleForm = reactive({
  status: 0,
  adminReply: ""
});

const {
  form,
  loading,
  columns,
  dataList,
  selectedNum,
  pagination,
  deviceDetection,
  onSearch,
  resetForm,
  onbatchDel,
  handleDelete,
  handleSizeChange,
  onSelectionCancel,
  handleCurrentChange,
  handleSelectionChange
} = useFeedback(tableRef);

const openHandleDialog = (row: any) => {
  activeFeedback.value = row;
  handleForm.status = Number(row.status ?? 0);
  handleForm.adminReply = row.adminReply || "";
  handleDialogVisible.value = true;
};

const submitFeedbackHandling = async () => {
  if (!activeFeedback.value) return;
  if (handleForm.status === 2 && !handleForm.adminReply.trim()) {
    message("标记为已处理时请填写回复内容", { type: "warning" });
    return;
  }

  handleLoading.value = true;
  try {
    const res = await handleFeedback(activeFeedback.value.feedbackId, {
      status: handleForm.status,
      adminReply: handleForm.adminReply.trim()
    });
    if (res.code === 0) {
      message("反馈处理结果已保存", { type: "success" });
      handleDialogVisible.value = false;
      await onSearch();
    } else {
      message(res.message || "保存反馈处理结果失败", { type: "error" });
    }
  } catch (error) {
    console.error("保存反馈处理结果失败:", error);
    message("保存反馈处理结果失败", { type: "error" });
  } finally {
    handleLoading.value = false;
  }
};
</script>

<template>
  <div :class="['flex', 'justify-between', deviceDetection() && 'flex-wrap']">
    <div
      :class="[deviceDetection() ? ['w-full', 'mt-2'] : 'w-[calc(100%-0px)]']"
    >
      <el-form
        ref="formRef"
        :inline="true"
        :model="form"
        class="search-form bg-bg_color w-[99/100] pl-8 pt-[12px] overflow-auto"
      >
        <el-form-item label="关键词：" prop="keyword">
          <el-input
            v-model="form.keyword"
            placeholder="请输入反馈内容关键词"
            clearable
            class="!w-[180px]"
          />
        </el-form-item>
        <el-form-item label="处理状态：" prop="status">
          <el-select v-model="form.status" placeholder="全部状态" clearable class="!w-[150px]">
            <el-option label="待处理" :value="0" />
            <el-option label="处理中" :value="1" />
            <el-option label="已处理" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :icon="useRenderIcon('ri:search-line')"
            :loading="loading"
            @click="onSearch"
          >
            搜索
          </el-button>
          <el-button :icon="useRenderIcon(Refresh)" @click="resetForm(formRef)">
            重置
          </el-button>
        </el-form-item>
      </el-form>

      <PureTableBar title="反馈管理" :columns="columns" @refresh="onSearch">
        <template v-slot="{ size, dynamicColumns }">
          <div
            v-if="selectedNum > 0"
            v-motion-fade
            class="bg-[var(--el-fill-color-light)] w-full h-[46px] mb-2 pl-4 flex items-center"
          >
            <div class="flex-auto">
              <span
                style="font-size: var(--el-font-size-base)"
                class="text-[rgba(42,46,54,0.5)] dark:text-[rgba(220,220,242,0.5)]"
              >
                已选 {{ selectedNum }} 项
              </span>
              <el-button type="primary" text @click="onSelectionCancel">
                取消选择
              </el-button>
            </div>
            <el-popconfirm title="是否确认删除?" @confirm="onbatchDel">
              <template #reference>
                <el-button type="danger" text class="mr-1">
                  批量删除
                </el-button>
              </template>
            </el-popconfirm>
          </div>
          <pure-table
            ref="tableRef"
            row-key="feedbackId"
            adaptive
            :adaptiveConfig="{ offsetBottom: 108 }"
            align-whole="center"
            table-layout="auto"
            :loading="loading"
            :size="size"
            :data="dataList"
            :columns="dynamicColumns"
            :pagination="{ ...pagination, size, pageSizes: [10, 20, 50, 100] }"
            :header-cell-style="{
              background: 'var(--el-fill-color-light)',
              color: 'var(--el-text-color-primary)'
            }"
            @selection-change="handleSelectionChange"
            @page-size-change="handleSizeChange"
            @page-current-change="handleCurrentChange"
          >
            <template #operation="{ row }">
              <el-button
                class="reset-margin"
                link
                type="primary"
                :size="size"
                :icon="useRenderIcon('ep:chat-dot-round')"
                @click="openHandleDialog(row)"
              >
                处理
              </el-button>
              <el-popconfirm
                :title="`是否确认删除反馈编号为 ${row.feedbackId} 的这条数据`"
                @confirm="handleDelete(row)"
              >
                <template #reference>
                  <el-button
                    class="reset-margin"
                    link
                    type="primary"
                    :size="size"
                    :icon="useRenderIcon(Delete)"
                  >
                    删除
                  </el-button>
                </template>
              </el-popconfirm>
            </template>
          </pure-table>
        </template>
      </PureTableBar>
    </div>

    <el-dialog
      v-model="handleDialogVisible"
      title="处理用户反馈"
      width="min(640px, calc(100vw - 32px))"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div v-if="activeFeedback" class="mb-5">
        <div class="mb-2 text-sm text-gray-500">
          #{{ activeFeedback.feedbackId }} · {{ activeFeedback.username || `用户 ${activeFeedback.userId}` }} · {{ activeFeedback.createTime }}
        </div>
        <div class="whitespace-pre-wrap break-words rounded border border-[var(--el-border-color)] bg-[var(--el-fill-color-light)] p-3 text-sm">
          {{ activeFeedback.feedback }}
        </div>
      </div>
      <el-form label-width="90px">
        <el-form-item label="处理状态">
          <el-select v-model="handleForm.status" class="w-full">
            <el-option label="待处理" :value="0" />
            <el-option label="处理中" :value="1" />
            <el-option label="已处理" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="回复用户">
          <el-input
            v-model="handleForm.adminReply"
            type="textarea"
            :rows="5"
            maxlength="500"
            show-word-limit
            resize="none"
            placeholder="填写处理进展或回复内容；标记为已处理时必须填写"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="handleLoading" @click="submitFeedbackHandling">
          保存处理结果
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-dropdown-menu__item i) {
  margin: 0;
}

:deep(.el-button:focus-visible) {
  outline: none;
}

.main-content {
  margin: 24px 24px 0 !important;
}

.search-form {
  :deep(.el-form-item) {
    margin-bottom: 12px;
  }
}
</style>
