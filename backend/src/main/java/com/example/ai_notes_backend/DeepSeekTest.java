package com.example.ai_notes_backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class DeepSeekTest {

    public static void main(String[] args) {
        try {
            // 你的 DeepSeek API Key
            String apiKey = "sk-93849e3744214fa9aa827d859cdeb69f";

            // DeepSeek Chat API URL
            String url = "https://api.deepseek.com/v1/chat/completions";

            // 要整理的文本
            String userText = """
                    TCP/IP协议包含了一系列的协议，也叫TCP/IP协议族（TCP/IP Protocol Suite，或TCP/IP Protocols），
                    简称TCP/IP。
                    """;

            // 构建 HTTP 客户端
            CloseableHttpClient httpClient = HttpClients.createDefault();
            HttpPost request = new HttpPost(url);

            // 设置请求头
            request.setHeader("Content-Type", "application/json");
            request.setHeader("Authorization", "Bearer " + apiKey);

            // 构建请求 body
            String jsonBody = """
                    {
                      "model": "deepseek-chat",
                      "messages": [
                        {"role": "system", "content": "请把内容整理成课堂笔记，要求：纯文本输出，不要使用#、*、-等Markdown符号，结构清晰，用缩进或编号表示层级"},
                        {"role": "user", "content": "%s"}
                      ],
                      "stream": false
                    }
                    """.formatted(userText.replace("\"", "\\\"").replace("\n", " "));

            request.setEntity(new StringEntity(jsonBody, "UTF-8"));

            // 执行请求
            CloseableHttpResponse response = httpClient.execute(request);

            // 读取响应
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.getEntity().getContent(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }

            // 打印原始 JSON（调试用）
            System.out.println("===== 原始返回 JSON =====");
            System.out.println(sb);

            // 使用 Jackson 解析 JSON
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(sb.toString());

            // 提取模型输出文本
            JsonNode choices = rootNode.path("choices");
            if (choices.isArray() && choices.size() > 0) {
                JsonNode messageNode = choices.get(0).path("message").path("content");
                if (!messageNode.isMissingNode()) {
                    String noteText = messageNode.asText();
                    System.out.println("\n===== 生成笔记 =====");
                    System.out.println(noteText);
                } else {
                    System.out.println("未解析到文本内容");
                }
            } else {
                System.out.println("返回 choices 为空");
            }

            response.close();
            httpClient.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}