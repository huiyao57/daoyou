package com.scenic.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * TTS 控制器
 * 使用 edge-tts (Python) 生成中文语音
 * 安装: pip install edge-tts
 *
 * 前端全自动链路:
 *   text → edge-tts → audio/mpeg blob → Web Audio API RMS 分析 → Live2D 口型驱动
 */
@RestController
@RequestMapping("/api")
public class TtsController {

    private static final Logger log = LoggerFactory.getLogger(TtsController.class);

    /**
     * TTS 生成接口
     * @param text 要朗读的文本
     * @return MP3 音频二进制流 (不落地，内存直接流转)
     */
    @GetMapping(value = "/tts", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> tts(@RequestParam("text") String text) {
        if (text == null || text.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        // 截断过长文本 (edge-tts 有限制)
        if (text.length() > 500) {
            text = text.substring(0, 500);
        }

        long startTime = System.currentTimeMillis();
        String logText = text.length() > 50 ? text.substring(0, 50) + "..." : text;
        log.info("📢 TTS 请求: text={}", logText);

        try {
            byte[] audioData = generateWithEdgeTts(text);
            long elapsed = System.currentTimeMillis() - startTime;
            log.info("✅ TTS 成功, 耗时={}ms, 大小={}bytes", elapsed, audioData.length);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("audio/mpeg"))
                    .header("X-TTS-Duration", String.valueOf(elapsed))
                    .body(audioData);

        } catch (Exception e) {
            log.error("❌ TTS 生成失败: {}", e.getMessage());
            return ResponseEntity.status(503)
                    .body(("TTS_ERROR: " + e.getMessage()).getBytes());
        }
    }

    /**
     * 调用 edge-tts 命令行工具生成语音
     *
     * edge-tts 是微软 Edge 浏览器 TTS 服务的 Python 封装
     * 特点: 免费、中文效果极佳、支持流式输出
     *
     * 音频输出到 stdout (--write-media -)，不落盘
     */
    private byte[] generateWithEdgeTts(String text) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "edge-tts",
                "--voice", "zh-CN-XiaoxiaoNeural",
                "--rate", "+0%",
                "--volume", "+0%",
                "--text", text,
                "--write-media", "-"
        );
        pb.redirectErrorStream(false);

        Process process = pb.start();

        // 读取 stdout (音频数据)
        ByteArrayOutputStream audioOut = new ByteArrayOutputStream(65536);
        byte[] buffer = new byte[8192];
        int bytesRead;
        try (InputStream stdout = process.getInputStream()) {
            while ((bytesRead = stdout.read(buffer)) != -1) {
                audioOut.write(buffer, 0, bytesRead);
            }
        }

        // 读取 stderr (日志/错误)
        String stderr;
        try (InputStream errStream = process.getErrorStream()) {
            stderr = new String(errStream.readAllBytes());
        }

        // 等待进程结束（最长 30 秒）
        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("edge-tts 进程执行超时 (30s)");
        }

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            throw new RuntimeException("edge-tts 异常退出, code=" + exitCode + ", stderr=" + stderr);
        }

        byte[] audioData = audioOut.toByteArray();
        if (audioData.length < 100) {
            throw new RuntimeException("TTS 生成数据过小 (" + audioData.length + " bytes), 可能为空音频");
        }

        return audioData;
    }
}
