package com.example.ai_notes_backend.service;

import com.alibaba.dashscope.aigc.multimodalconversation.*;
import com.alibaba.dashscope.common.MultiModalMessage;
import com.alibaba.dashscope.common.Role;
import com.alibaba.dashscope.exception.ApiException;
import com.alibaba.dashscope.exception.NoApiKeyException;
import com.alibaba.dashscope.exception.UploadFileException;
import com.example.ai_notes_backend.utils.PublicUrlHandler;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class AsrService {

    private static final String DASHSCOPE_API_KEY = "sk-d6cbb4de0c3f4d1bb838378178ca72b7";
    private static final String DEEPSEEK_API_KEY = "sk-93849e3744214fa9aa827d859cdeb69f";

    /**
     * 核心方法：本地文件 → OSS → ASR → DeepSeek
     */
    public String processFile(String filePath) {
        try {
            // 上传到 OSS
            String ossUrl = PublicUrlHandler.uploadFileAndGetUrl(DASHSCOPE_API_KEY, "qwen3-asr-flash", filePath);
            System.out.println("OSS URL: " + ossUrl);

            // ASR 转写
            String transcript = asrTranscribe(ossUrl);
            System.out.println("ASR 转写结果: " + transcript);

            if (transcript == null || transcript.isEmpty()) {
                return "ASR 转写失败";
            }

            // DeepSeek 整理
            String note = deepSeek(transcript);
            return note;

        } catch (Exception e) {
            e.printStackTrace();
            return "处理失败: " + e.getMessage();
        }
    }

    /**
     * 调用 DashScope ASR
     */
    private String asrTranscribe(String ossUrl) throws ApiException, NoApiKeyException, UploadFileException {

        MultiModalConversation conv = new MultiModalConversation();

        // 构建用户消息
        MultiModalMessage userMessage = MultiModalMessage.builder()
                .role(Role.USER.getValue())
                .content(Collections.singletonList(Collections.singletonMap("audio", ossUrl)))
                .build();

        // 构建参数
        MultiModalConversationParam param = MultiModalConversationParam.builder()
                .apiKey(DASHSCOPE_API_KEY)
                .model("qwen3-asr-flash")
                .message(userMessage)
                .build();

        // 调用 ASR
        MultiModalConversationResult result = conv.call(param);

        // 解析结果
        if (result.getOutput() != null &&
            result.getOutput().getChoices() != null &&
            !result.getOutput().getChoices().isEmpty() &&
            result.getOutput().getChoices().get(0).getMessage() != null &&
            result.getOutput().getChoices().get(0).getMessage().getContent() != null &&
            !result.getOutput().getChoices().get(0).getMessage().getContent().isEmpty()) {

            Object textObj = result.getOutput()
                    .getChoices()
                    .get(0)
                    .getMessage()
                    .getContent()
                    .get(0)
                    .get("text");

            return textObj != null ? textObj.toString() : "[没有获取到转文字内容]";
        }

        return "[没有获取到转文字内容]";
    }

    private String deepSeek(String text) throws Exception {
    // 配置 HTTP 超时，避免大文件报 Connection reset
    RequestConfig requestConfig = RequestConfig.custom()
            .setConnectTimeout(30000)
            .setSocketTimeout(300000)
            .build();

    CloseableHttpClient httpClient = HttpClients.custom()
            .setDefaultRequestConfig(requestConfig)
            .build();

    List<String> chunks = splitTextIntoChunks(text, 3000); // 分段处理大文本
    StringBuilder finalNote = new StringBuilder();

    for (String chunk : chunks) {
        HttpPost request = new HttpPost("https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions");
        request.setHeader("Content-Type", "application/json");
        // 用你的 DashScope OpenAI 兼容接口 API_KEY
        request.setHeader("Authorization", "Bearer " + DASHSCOPE_API_KEY);

        String jsonBody = """
                {
                  "model": "qwen3.5-plus",
                  "messages": [
                    {"role": "system", "content": "请整理为课堂笔记，纯文本，层次分明，结构清晰"},
                    {"role": "user", "content": "%s"}
                  ],
                  "extra_body": {"enable_thinking": true}
                }
                """.formatted(chunk.replace("\"", "\\\"").replace("\n", " "));

        request.setEntity(new StringEntity(jsonBody, "UTF-8"));

        CloseableHttpResponse response = httpClient.execute(request);
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.getEntity().getContent(), "UTF-8")
        );

        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }

        // 解析 JSON 返回
        JSONObject root = new JSONObject(sb.toString());
        JSONArray choices = root.getJSONArray("choices");
        String notePart = choices.getJSONObject(0).getJSONObject("message").getString("content");

        finalNote.append(notePart).append("\n");

        response.close();
    }

    httpClient.close();
    return finalNote.toString();
}

// 保留分段辅助方法
private List<String> splitTextIntoChunks(String text, int chunkSize) {
    List<String> chunks = new ArrayList<>();
    int start = 0;
    while (start < text.length()) {
        int end = Math.min(text.length(), start + chunkSize);
        chunks.add(text.substring(start, end));
        start = end;
    }
    return chunks;
}
}