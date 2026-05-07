package com.scenic.util;

import java.util.ArrayList;
import java.util.List;

public class TextSplitter {

    /**
     * 按段落分割文本，合并短段落，保证每个 chunk 不超过 maxLength
     */
    public static List<String> split(String text, int maxLength) {
        List<String> chunks = new ArrayList<>();

        if (text == null || text.trim().isEmpty()) {
            return chunks;
        }

        // 按换行符分割
        String[] paragraphs = text.split("\n");
        StringBuilder currentChunk = new StringBuilder();

        for (String para : paragraphs) {
            para = para.trim();
            if (para.isEmpty()) continue;

            // 如果当前 chunk 加上新段落超过限制，先保存当前 chunk
            if (currentChunk.length() + para.length() > maxLength) {
                if (!currentChunk.isEmpty()) {
                    chunks.add(currentChunk.toString().trim());
                    currentChunk = new StringBuilder();
                }
            }

            // 如果单段就超过限制，强制截断
            if (para.length() > maxLength) {
                chunks.add(para.substring(0, maxLength));
            } else {
                currentChunk.append(para).append("\n");
            }
        }

        // 添加最后一个 chunk
        if (!currentChunk.isEmpty()) {
            chunks.add(currentChunk.toString().trim());
        }

        return chunks;
    }
}
