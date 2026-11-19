<script setup lang="ts">
import { onBeforeUnmount, ref } from "vue";
import { ElMessage } from "element-plus";
import ReCol from "@/components/ReCol";
import { formRules } from "../utils/rule";
import { FormProps } from "../utils/types";

const props = withDefaults(defineProps<FormProps>(), {
  formInline: () => ({
    title: "新增",
    artistId: null,
    artistName: "",
    songId: null,
    songName: "",
    album: "",
    style: [],
    releaseTime: null,
    coverFile: null,
    audioFile: null,
    audioDuration: "",
    audioUrl: ""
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
const audioUploadRef = ref();
const newFormInline = ref(props.formInline);
const audioPreviewUrl = ref("");

function getRef() {
  return ruleFormRef.value;
}

function handleImageChange(file) {
  newFormInline.value.coverFile = file.raw ?? null;
}

function handleImageRemove() {
  newFormInline.value.coverFile = null;
}

function handleAudioChange(file) {
  const rawFile = file.raw as File | undefined;
  if (!rawFile) return;
  if (!rawFile.name.toLowerCase().endsWith(".mp3") || rawFile.size > 100 * 1024 * 1024) {
    ElMessage.warning(rawFile.size > 100 * 1024 * 1024
      ? "音源文件不能超过 100 MB"
      : "目前仅支持 MP3 音源");
    audioUploadRef.value?.clearFiles();
    newFormInline.value.audioFile = null;
    return;
  }

  if (audioPreviewUrl.value) URL.revokeObjectURL(audioPreviewUrl.value);
  newFormInline.value.audioFile = rawFile;
  newFormInline.value.audioDuration = "";
  audioPreviewUrl.value = URL.createObjectURL(rawFile);
}

function handleAudioRemove() {
  if (audioPreviewUrl.value) URL.revokeObjectURL(audioPreviewUrl.value);
  audioPreviewUrl.value = "";
  newFormInline.value.audioFile = null;
  newFormInline.value.audioDuration = "";
}

function handleAudioMetadata(event: Event) {
  const seconds = (event.target as HTMLAudioElement).duration;
  if (Number.isFinite(seconds) && seconds > 0) {
    newFormInline.value.audioDuration = seconds.toFixed(2);
  } else {
    newFormInline.value.audioDuration = "";
    ElMessage.warning("无法读取音源时长，请检查音频文件");
  }
}

onBeforeUnmount(() => {
  if (audioPreviewUrl.value) URL.revokeObjectURL(audioPreviewUrl.value);
});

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
      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="歌手编号" prop="artistId">
          <el-input
            v-model="newFormInline.artistId"
            clearable
            disabled
            placeholder="newFormInline.artistId"
          />
        </el-form-item>
      </re-col>

      <re-col
        v-if="newFormInline.title === '修改'"
        :value="12"
        :xs="24"
        :sm="24"
      >
        <el-form-item label="歌手" prop="artistName">
          <el-input
            v-model="newFormInline.artistName"
            clearable
            disabled
            placeholder="newFormInline.artistName"
          />
        </el-form-item>
      </re-col>

      <re-col
        v-if="newFormInline.title === '修改'"
        :value="12"
        :xs="24"
        :sm="24"
      >
        <el-form-item label="歌曲编号" prop="songId">
          <el-input
            v-model="newFormInline.songId"
            clearable
            disabled
            placeholder="newFormInline.songId"
          />
        </el-form-item>
      </re-col>

      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="歌名" prop="songName" required>
          <el-input
            v-model="newFormInline.songName"
            clearable
            placeholder="请输入歌名"
          />
        </el-form-item>
      </re-col>

      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="专辑" prop="album" required>
          <el-input
            v-model="newFormInline.album"
            clearable
            placeholder="请输入专辑"
          />
        </el-form-item>
      </re-col>

      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="发行日期" prop="releaseTime" required>
          <el-date-picker
            v-model="newFormInline.releaseTime"
            type="date"
            placeholder="请选择发行日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
      </re-col>

      <re-col :value="12" :xs="24" :sm="24">
        <el-form-item label="曲风">
          <el-select
            v-model="newFormInline.style"
            placeholder="请选择曲风"
            class="w-full"
            clearable
            multiple
          >
            <el-option
              v-for="(item, index) in styleOptions"
              :key="index"
              :label="item"
              :value="item"
            >
              {{ item }}
            </el-option>
          </el-select>
        </el-form-item>
      </re-col>

      <re-col>
        <el-form-item :label="newFormInline.title === '新增' ? '歌曲封面' : '更换封面'">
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

      <re-col>
        <el-form-item :label="newFormInline.title === '新增' ? '歌曲音源' : '更换音源'">
          <div class="w-full space-y-2">
            <el-upload
              ref="audioUploadRef"
              accept=".mp3,audio/mpeg"
              :auto-upload="false"
              :limit="1"
              :on-change="handleAudioChange"
              :on-remove="handleAudioRemove"
            >
              <el-button type="primary" plain>
                {{ newFormInline.audioFile ? '重新选择音源' : '选择 MP3 音源' }}
              </el-button>
            </el-upload>
            <div v-if="newFormInline.title === '修改' && newFormInline.audioUrl && !audioPreviewUrl" class="text-sm text-gray-500">
              当前歌曲已有音源，选择新文件即可替换。
            </div>
            <audio
              v-if="audioPreviewUrl"
              :src="audioPreviewUrl"
              controls
              class="w-full max-w-lg"
              @loadedmetadata="handleAudioMetadata"
            />
            <span v-if="newFormInline.audioDuration" class="text-xs text-gray-500">
              音源时长：{{ newFormInline.audioDuration }} 秒
            </span>
          </div>
        </el-form-item>
      </re-col>
    </el-row>
  </el-form>
</template>
