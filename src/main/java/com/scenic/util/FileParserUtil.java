package com.scenic.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class FileParserUtil {

    public static String parse(MultipartFile file) throws Exception {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("文件名为空");
        }

        String lowerName = filename.toLowerCase();
        try (InputStream is = file.getInputStream()) {
            if (lowerName.endsWith(".docx")) {
                return parseDocx(is);
            } else if (lowerName.endsWith(".pdf")) {
                return parsePdf(is);
            } else if (lowerName.endsWith(".txt")) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            } else {
                throw new IllegalArgumentException("不支持的文件格式，仅支持 .docx, .pdf, .txt");
            }
        }
    }

    private static String parseDocx(InputStream is) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(is)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph para : doc.getParagraphs()) {
                sb.append(para.getText()).append("\n");
            }
            return sb.toString();
        }
    }

    private static String parsePdf(InputStream is) throws Exception {
        try (PDDocument doc = Loader.loadPDF(is.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        }
    }
}
