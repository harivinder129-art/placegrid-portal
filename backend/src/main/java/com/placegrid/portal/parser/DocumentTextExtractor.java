package com.placegrid.portal.parser;

import com.placegrid.portal.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class DocumentTextExtractor {

    public String extractText(String originalFilename, String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new BadRequestException("Uploaded resume file is empty");
        }
        String lowerName = originalFilename == null ? "" : originalFilename.toLowerCase(Locale.ROOT);
        String lowerType = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);

        try {
            if (lowerName.endsWith(".pdf") || lowerType.contains("pdf")) {
                return normalizeText(extractFromPdf(bytes));
            }
            if (lowerName.endsWith(".docx") || lowerType.contains("wordprocessingml")) {
                return normalizeText(extractFromDocx(bytes));
            }
            if (lowerName.endsWith(".txt") || lowerType.startsWith("text/plain")) {
                return normalizeText(new String(bytes, StandardCharsets.UTF_8));
            }
            throw new BadRequestException("Unsupported resume format. Please upload PDF, DOCX, or TXT.");
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Failed to read resume document content: " + ex.getMessage());
        }
    }

    private String extractFromPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private String extractFromDocx(byte[] bytes) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            for (XWPFHeader header : doc.getHeaderList()) {
                for (XWPFParagraph p : header.getParagraphs()) {
                    appendLine(sb, p.getText());
                }
            }
            for (XWPFParagraph paragraph : doc.getParagraphs()) {
                appendLine(sb, paragraph.getText());
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        appendLine(sb, cell.getText());
                    }
                }
            }
            for (XWPFFooter footer : doc.getFooterList()) {
                for (XWPFParagraph p : footer.getParagraphs()) {
                    appendLine(sb, p.getText());
                }
            }
        }
        return sb.toString();
    }

    private void appendLine(StringBuilder sb, String text) {
        if (text != null && !text.isBlank()) {
            sb.append(text.trim()).append('\n');
        }
    }

    private String normalizeText(String raw) {
        if (raw == null) {
            return "";
        }
        String unified = raw
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace('\u00A0', ' ')
                .replace("•", "- ")
                .replace("●", "- ")
                .replace("▪", "- ")
                .replace("–", "-")
                .replace("—", "-");
        StringBuilder cleaned = new StringBuilder();
        int emptyStreak = 0;
        for (String line : unified.split("\n")) {
            String trimmed = line.replaceAll("[ \\t]{2,}", " ").trim();
            if (trimmed.isEmpty()) {
                emptyStreak++;
                if (emptyStreak <= 1) {
                    cleaned.append('\n');
                }
            } else {
                emptyStreak = 0;
                cleaned.append(trimmed).append('\n');
            }
        }
        return cleaned.toString().trim();
    }
}
