<script setup lang="ts">
import { ref } from "vue";
import ReCol from "@/components/ReCol";
import { formRules } from "../utils/rule";
import { FormProps } from "../utils/types";

const props = withDefaults(defineProps<FormProps>(), {
  formInline: () => ({
    formTitle: "新增",
    playlistId: 0,
    title: "",
    style: "",
    introduction: "",
    coverFile: null
  })
});

const styleOptions = [
  "节奏布鲁斯",
  "欧美流行",
  "华语流行",
  "粤语流行",
  "国风流行",
  "韩国流行",
  "日本流行",
  "嘻哈说唱",
  "非洲节拍",
  "原声带",
  "轻音乐",
  "摇滚",
  "朋克",
  "电子",
  "国风",
  "乡村",
  "古典"
];

const ruleFormRef = ref();
const newFormInline = ref(props.formInline);

function getRef() {
  return ruleFormRef.value;
}

function handleImageChange(file) {
  newFormInline.value.coverFile = file.raw ?? null;
}

function handleImageRemove() {
  newFormInline.value.coverFile = null;
}

defineExpose({ getRef });
</script>

<template>
  <el-form
    ref="ruleFormRef"
    :model="newFormInline"
    :rules="formRules"
    label-width="82px"
  >
    <el-row :gutter="30">
      <re-col
        v-if="newFormInline.formTitle === '修改'"
        :value="12"
        :xs="24"
        :sm="24"
      >
        <el-form-item label="歌单编号" prop="playlistId">
          <el-input
            v-model="newFormInline.playlistId"
            disabled
            placeholder="newFormInline.playlistId"
          />
        </el-form-item>
      </re-col>

      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="歌单" prop="title" required>
          <el-input
            v-model="newFormInline.title"
            clearable
            placeholder="请输入歌单"
          />
        </el-form-item>
      </re-col>

      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="风格">
          <el-select
            v-model="newFormInline.style"
            placeholder="请选择风格"
            class="w-full"
            clearable
          >
            <el-option
              v-for="(item, index) in styleOptions"
              :key="index"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>
      </re-col>

      <re-col>
        <el-form-item label="简介">
          <el-input
            v-model="newFormInline.introduction"
            placeholder="请输入简介"
            type="textarea"
            line-number
            :autosize="{ minRows: 4, maxRows: 10 }"
          />
        </el-form-item>
      </re-col>

      <re-col>
        <el-form-item :label="newFormInline.formTitle === '新增' ? '歌单封面' : '更换封面'">
          <el-upload
            accept="image/jpeg,image/png,image/webp"
            list-type="picture-card"
            :auto-upload="false"
            :limit="1"
            :on-change="handleImageChange"
            :on-remove="handleImageRemove"
          >
            <span class="text-2xl">+</span>
          </el-upload>
        </el-form-item>
      </re-col>
    </el-row>
  </el-form>
</template>
