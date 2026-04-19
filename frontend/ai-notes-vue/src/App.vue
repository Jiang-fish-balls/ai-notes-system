<template>
  <div class="app-container">
    <h1>课堂音频上传 & 实时生成笔记</h1>

    <!-- 上传区域 -->
    <div class="upload-section">
      <input type="file" @change="onFileChange" accept=".mp3,.wav,.m4a,.flac" />
      <button @click="uploadFile" :disabled="!selectedFile || loading">上传并生成笔记</button>
    </div>

    <!-- 左右分栏 -->
    <div class="main-content">
      <!-- 左边：日志 -->
      <div class="left-panel">
        <h2>处理日志</h2>
        <ul v-if="logs.length">
          <li v-for="(log, index) in logs" :key="index">{{ log }}</li>
        </ul>
        <p v-if="error" class="error">错误: {{ error }}</p>
      </div>

      <!-- 右边：整理后的笔记 -->
      <div class="right-panel">
        <h2>整理结果</h2>
        <textarea v-if="note" readonly>{{ note }}</textarea>
      </div>
    </div>
  </div>
</template>

<script>
import { ref } from "vue";
import axios from "axios";

export default {
  setup() {
    const selectedFile = ref(null);
    const note = ref('');
    const error = ref('');
    const loading = ref(false);
    const logs = ref([]);

    function onFileChange(event) {
      selectedFile.value = event.target.files[0];
      note.value = '';
      error.value = '';
      logs.value = [];
    }

    async function uploadFile() {
      if (!selectedFile.value) return;

      loading.value = true;
      note.value = '';
      error.value = '';
      logs.value = [];

      logs.value.push('开始上传文件...');

      const formData = new FormData();
      formData.append('file', selectedFile.value);

      try {
        const response = await axios.post(
          'http://localhost:8080/api/asr/upload',
          formData,
          {
            headers: { 'Content-Type': 'multipart/form-data' },
          }
        );

        logs.value.push('文件上传成功，开始处理 ASR 转写...');
        logs.value.push('整理笔记中，请稍候...');

        // 后端返回整理后的笔记
        let finalText = response.data || '';
        note.value = finalText;
        logs.value.push('处理完成，整理笔记生成成功！');

      } catch (err) {
        console.error(err);
        error.value = err.response?.data || err.message;
        logs.value.push('处理失败');
      } finally {
        loading.value = false;
      }
    }

    return { selectedFile, note, error, loading, logs, onFileChange, uploadFile };
  }
};
</script>

<style scoped>
/* 容器居中 */
.app-container {
  max-width: 1000px;
  margin: 40px auto;
  font-family: "Segoe UI", Tahoma, Geneva, Verdana, sans-serif;
  text-align: center;
}

h1 {
  margin-bottom: 30px;
  color: #333;
}

/* 上传区域 */
.upload-section {
  margin-bottom: 30px;
}

.upload-section input {
  padding: 6px 10px;
  margin-right: 10px;
  font-size: 14px;
}

.upload-section button {
  padding: 6px 14px;
  font-size: 14px;
  cursor: pointer;
  background-color: #4caf50;
  color: white;
  border: none;
  border-radius: 4px;
}

.upload-section button:disabled {
  background-color: #9e9e9e;
  cursor: not-allowed;
}

/* 左右布局 */
.main-content {
  display: flex;
  gap: 20px;
  justify-content: center;
  align-items: flex-start;
}

.left-panel, .right-panel {
  flex: 1;
  padding: 15px;
  border: 1px solid #ddd;
  border-radius: 6px;
  background-color: #fafafa;
  box-shadow: 0 2px 6px rgba(0,0,0,0.05);
}

.left-panel h2, .right-panel h2 {
  margin-bottom: 15px;
  font-size: 18px;
  color: #555;
}

/* 日志列表 */
ul {
  max-height: 400px;
  overflow-y: auto;
  padding-left: 20px;
  text-align: left;
}

.error {
  color: red;
  font-weight: bold;
}

/* 整理笔记 */
.right-panel textarea {
  width: 100%;
  height: 400px;
  resize: none;
  padding: 10px;
  font-family: Consolas, "Courier New", monospace;
  font-size: 14px;
}
</style>