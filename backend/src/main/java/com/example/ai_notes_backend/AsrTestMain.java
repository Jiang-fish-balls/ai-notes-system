package com.example.ai_notes_backend;

import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversation;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationParam;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationResult;
import com.alibaba.dashscope.common.MultiModalMessage;
import com.alibaba.dashscope.common.Role;
import com.alibaba.dashscope.exception.ApiException;
import com.alibaba.dashscope.exception.NoApiKeyException;
import com.alibaba.dashscope.exception.UploadFileException;

import java.util.Collections;

public class AsrTestMain {

    // 你的 DashScope API Key
    private static final String API_KEY = "sk-d6cbb4de0c3f4d1bb838378178ca72b7";

    public static String transcribeOssUrl(String ossUrl) {
        MultiModalConversation conv = new MultiModalConversation();

        // 构建用户消息
        MultiModalMessage userMessage = MultiModalMessage.builder()
                .role(Role.USER.getValue())
                .content(Collections.singletonList(Collections.singletonMap("audio", ossUrl)))
                .build();

        MultiModalConversationParam param = MultiModalConversationParam.builder()
                .apiKey(API_KEY)
                .model("qwen3-asr-flash")
                .message(userMessage)
                .build();

        try {
            MultiModalConversationResult result = conv.call(param);

            // 直接安全获取文字内容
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

                if (textObj != null) {
                    return textObj.toString(); // 返回转文字内容
                }
            }

            return "[没有获取到转文字内容]";
        } catch (ApiException | NoApiKeyException | UploadFileException e) {
            e.printStackTrace();
            return "[转写失败: " + e.getMessage() + "]";
        }
    }

    public static void main(String[] args) {
        // 这里直接写 OSS 临时 URL
        String ossUrl = "oss://dashscope-instant/126b88a5d3958ef750b357349d49ada4/2026-03-19/c02cda28-8c3d-4dfa-bc59-18d41b4ea98f/lecture1.mp3";

        String text = transcribeOssUrl(ossUrl);
        System.out.println("ASR 转写内容:\n" + text);
    }
}