package com.project.platform.service;

import com.project.platform.exception.CustomException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;

@Service
public class LearningDocumentReader {
    public String extract(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 8 * 1024 * 1024) throw new CustomException("请选择不超过 8 MB 的资料");
        String name = Objects.toString(file.getOriginalFilename(), "").toLowerCase(Locale.ROOT);
        try {
            if (name.endsWith(".txt") || name.endsWith(".md")) {
                return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file.getBytes())).toString().replaceFirst("^\\uFEFF", "");
            }
            if (name.endsWith(".docx")) {
                try (var input = file.getInputStream(); var doc = new XWPFDocument(input); var reader = new XWPFWordExtractor(doc)) {
                    return reader.getText();
                }
            }
            if (name.endsWith(".pdf")) {
                try (var pdf = Loader.loadPDF(file.getBytes())) {
                    if (pdf.getNumberOfPages() > 100) throw new CustomException("PDF 最多支持 100 页，请拆分后导入");
                    String result = new PDFTextStripper().getText(pdf);
                    if (result.isBlank()) throw new CustomException("该 PDF 没有可提取的文字，请使用可复制文字的 PDF 或导入文本");
                    return result;
                }
            }
        } catch (CustomException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new CustomException("无法读取资料，请检查格式、编码或文件是否加密");
        }
        throw new CustomException("支持 UTF-8 TXT、Markdown、DOCX 和文字型 PDF");
    }
}
