package com.recruitflow.integration.document;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Apache PDFBox processor for extracting text from PDF resumes and rendering clean,
 * ATS-compatible customized PDF resumes from DOCX documents.
 */
@Component
public class PdfResumeProcessor {

    public List<String> extractLines(Path pdfPath) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfPath.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String raw = stripper.getText(doc);
            return Arrays.stream(raw.split("\\r?\\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
        }
    }

    public void renderDocxToPdf(Path docxPath, Path pdfPath) throws IOException {
        List<ParagraphBlock> blocks = new ArrayList<>();
        try (InputStream in = Files.newInputStream(docxPath);
             XWPFDocument docx = new XWPFDocument(in)) {
            for (XWPFParagraph p : docx.getParagraphs()) {
                addBlock(blocks, p);
            }
            for (XWPFTable table : docx.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph p : cell.getParagraphs()) {
                            addBlock(blocks, p);
                        }
                    }
                }
            }
        }
        renderBlocksToPdf(blocks, pdfPath);
    }

    public void renderTextToPdf(String title, String subtitle, List<String> lines, Path pdfPath) throws IOException {
        List<ParagraphBlock> blocks = new ArrayList<>();
        if (title != null && !title.isBlank()) {
            blocks.add(new ParagraphBlock(title, true, 15));
        }
        if (subtitle != null && !subtitle.isBlank()) {
            blocks.add(new ParagraphBlock(subtitle, false, 9.5f));
        }
        for (String line : lines) {
            boolean isHeader = line.equals(line.toUpperCase()) && line.length() > 3 && line.length() < 45;
            blocks.add(new ParagraphBlock(line, isHeader, isHeader ? 11 : 10));
        }
        renderBlocksToPdf(blocks, pdfPath);
    }

    private void addBlock(List<ParagraphBlock> blocks, XWPFParagraph p) {
        String text = p.getText();
        if (text == null || text.isBlank()) return;
        boolean bold = !p.getRuns().isEmpty() && p.getRuns().get(0).isBold();
        float size = 10f;
        if (!p.getRuns().isEmpty() && p.getRuns().get(0).getFontSizeAsDouble() != null) {
            size = p.getRuns().get(0).getFontSizeAsDouble().floatValue();
        }
        blocks.add(new ParagraphBlock(text.trim(), bold, Math.max(9f, Math.min(size, 16f))));
    }

    private void renderBlocksToPdf(List<ParagraphBlock> blocks, Path pdfPath) throws IOException {
        Files.createDirectories(pdfPath.getParent());
        try (PDDocument pdf = new PDDocument()) {
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font boldFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            float margin = 48f;
            float maxWidth = PDRectangle.LETTER.getWidth() - 2 * margin;
            float yStart = PDRectangle.LETTER.getHeight() - margin;
            float y = yStart;

            PDPage page = new PDPage(PDRectangle.LETTER);
            pdf.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(pdf, page);

            try {
                for (ParagraphBlock block : blocks) {
                    PDType1Font font = block.bold ? boldFont : regular;
                    float fontSize = block.fontSize;
                    float leading = fontSize * 1.42f;
                    List<String> wrapped = wrapText(sanitizeForPdf(block.text), font, fontSize, maxWidth);

                    if (block.bold && y < yStart - 10) {
                        y -= 6f;
                    }

                    for (String line : wrapped) {
                        if (y - leading < margin) {
                            cs.close();
                            page = new PDPage(PDRectangle.LETTER);
                            pdf.addPage(page);
                            cs = new PDPageContentStream(pdf, page);
                            y = yStart;
                        }
                        cs.beginText();
                        cs.setFont(font, fontSize);
                        cs.newLineAtOffset(margin, y);
                        cs.showText(line);
                        cs.endText();
                        y -= leading;
                    }
                    y -= 3f;
                }
            } finally {
                cs.close();
            }

            pdf.save(pdfPath.toFile());
        }
    }

    private List<String> wrapText(String text, PDType1Font font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            float width = font.getStringWidth(candidate) / 1000f * fontSize;
            if (width > maxWidth && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    private String sanitizeForPdf(String text) {
        if (text == null) return "";
        return text
                .replace('\u2022', '-')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\u201C', '"')
                .replace('\u201D', '"')
                .replaceAll("[^\\x20-\\x7E]", " ");
    }

    private record ParagraphBlock(String text, boolean bold, float fontSize) {}
}
