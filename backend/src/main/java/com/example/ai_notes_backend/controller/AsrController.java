package com.example.ai_notes_backend.controller;

import com.example.ai_notes_backend.service.AsrService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileOutputStream;

@RestController
@RequestMapping("/api/asr")
public class AsrController {

    @Autowired
    private AsrService asrService;

    /**
     * 上传文件并返回整理后的课堂笔记
     */
    @PostMapping("/upload")
    public String uploadAudio(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return "文件为空";
        }

        try {
            // 保存到临时文件
            File tempFile = File.createTempFile("asr_upload_", "_" + file.getOriginalFilename());
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                fos.write(file.getBytes());
            }

            // 处理文件：OSS → ASR → DeepSeek
            String result = asrService.processFile(tempFile.getAbsolutePath());

            // 删除临时文件
            tempFile.delete();

            return result;

        } catch (Exception e) {
            e.printStackTrace();
            return "处理失败: " + e.getMessage();
        }
    }
}