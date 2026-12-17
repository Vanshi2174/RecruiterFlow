package com.recruitflow.integration.document;

import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Apache POI DOCX parser and style-preserving run-by-run XML rewriter.
 * Preserves font family, size, bold/italic, underline, color, alignment, and tables.
 */
@Component
public class DocxResumeProcessor {

    public record ExtractedResumeStructure(
            String summary,
            List<String> experienceParagraphs,
            List<String> skillsLines,
            List<String> allParagraphs
    ) {}

    private static final List<String> SUMMARY_HEADERS = List.of(
            "PROFESSIONAL SUMMARY", "EXECUTIVE SUMMARY", "SUMMARY", "PROFILE"
    );
    private static final List<String> EXPERIENCE_HEADERS = List.of(
            "PROJECT EXPERIENCE", "PROFESSIONAL EXPERIENCE", "WORK EXPERIENCE", "EXPERIENCE", "PROJECTS"
    );
    private static final List<String> SKILLS_HEADERS = List.of(
            "TECHNICAL SKILLS", "CORE COMPETENCIES", "SKILLS", "TECHNOLOGIES"
    );
    private static final List<String> SECTION_STOPPERS = List.of(
            "EDUCATION", "CERTIFICATIONS", "AWARDS", "PUBLICATIONS", "REFERENCES"
    );

    public ExtractedResumeStructure extractStructure(Path docxPath) throws IOException {
        try (InputStream in = Files.newInputStream(docxPath);
             XWPFDocument doc = new XWPFDocument(in)) {
            List<String> allParagraphs = new ArrayList<>();
            for (XWPFParagraph p : doc.getParagraphs()) {
                String text = normalize(p.getText());
                if (!text.isEmpty()) {
                    allParagraphs.add(text);
                }
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph p : cell.getParagraphs()) {
                            String text = normalize(p.getText());
                            if (!text.isEmpty()) {
                                allParagraphs.add(text);
                            }
                        }
                    }
                }
            }
            return classifyParagraphs(allParagraphs);
        }
    }

    public ExtractedResumeStructure classifyParagraphs(List<String> allParagraphs) {
        StringBuilder summary = new StringBuilder();
        List<String> experience = new ArrayList<>();
        List<String> skills = new ArrayList<>();

        String currentSection = "NONE";
        for (String line : allParagraphs) {
            String upper = line.toUpperCase(Locale.ROOT).replaceAll("[:\\-]+$", "").trim();
            if (SUMMARY_HEADERS.contains(upper)) {
                currentSection = "SUMMARY";
                continue;
            }
            if (EXPERIENCE_HEADERS.contains(upper)) {
                currentSection = "EXPERIENCE";
                continue;
            }
            if (SKILLS_HEADERS.contains(upper)) {
                currentSection = "SKILLS";
                continue;
            }
            if (SECTION_STOPPERS.contains(upper)) {
                currentSection = "OTHER";
                continue;
            }

            switch (currentSection) {
                case "SUMMARY" -> {
                    if (!summary.isEmpty()) summary.append("\n");
                    summary.append(line);
                }
                case "EXPERIENCE" -> experience.add(line);
                case "SKILLS" -> skills.add(line);
                default -> { /* header or non-target section */ }
            }
        }

        if (summary.isEmpty() && !allParagraphs.isEmpty()) {
            summary.append(allParagraphs.stream().limit(3).reduce((a, b) -> a + " " + b).orElse(""));
        }
        if (experience.isEmpty() && allParagraphs.size() > 3) {
            experience.addAll(allParagraphs.subList(3, Math.min(allParagraphs.size(), 10)));
        }

        return new ExtractedResumeStructure(summary.toString(), experience, skills, allParagraphs);
    }

    /**
     * Rewrites summary, experience paragraphs, and skills in-place in a copy of the source DOCX,
     * preserving existing run formatting (font, size, bold, italic, color) and table layouts.
     */
    public void rewritePreservingStyles(
            Path sourceDocx,
            Path targetDocx,
            String rewrittenSummary,
            List<String> rewrittenExperience,
            List<String> rewrittenSkills
    ) throws IOException {
        Files.createDirectories(targetDocx.getParent());
        try (InputStream in = Files.newInputStream(sourceDocx);
             XWPFDocument doc = new XWPFDocument(in)) {

            List<XWPFParagraph> orderedParagraphs = collectAllParagraphs(doc);
            String currentSection = "NONE";
            boolean summaryReplaced = false;
            int expIdx = 0;
            int skillIdx = 0;

            for (XWPFParagraph p : orderedParagraphs) {
                String text = normalize(p.getText());
                if (text.isEmpty()) {
                    continue;
                }
                String upper = text.toUpperCase(Locale.ROOT).replaceAll("[:\\-]+$", "").trim();

                if (SUMMARY_HEADERS.contains(upper)) {
                    currentSection = "SUMMARY";
                    continue;
                }
                if (EXPERIENCE_HEADERS.contains(upper)) {
                    currentSection = "EXPERIENCE";
                    continue;
                }
                if (SKILLS_HEADERS.contains(upper)) {
                    currentSection = "SKILLS";
                    continue;
                }
                if (SECTION_STOPPERS.contains(upper)) {
                    currentSection = "OTHER";
                    continue;
                }

                if ("SUMMARY".equals(currentSection) && !summaryReplaced && rewrittenSummary != null && !rewrittenSummary.isBlank()) {
                    overwriteParagraphRunsPreservingStyle(p, rewrittenSummary.trim());
                    summaryReplaced = true;
                } else if ("EXPERIENCE".equals(currentSection)
                        && rewrittenExperience != null
                        && expIdx < rewrittenExperience.size()
                        && !isLikelyRoleHeading(text)) {
                    overwriteParagraphRunsPreservingStyle(p, rewrittenExperience.get(expIdx++));
                } else if ("SKILLS".equals(currentSection)
                        && rewrittenSkills != null
                        && skillIdx < rewrittenSkills.size()) {
                    overwriteParagraphRunsPreservingStyle(p, rewrittenSkills.get(skillIdx++));
                }
            }

            try (OutputStream out = Files.newOutputStream(targetDocx)) {
                doc.write(out);
            }
        }
    }

    /**
     * Builds a clean formatted DOCX when the candidate's original file is a PDF (or when creating a sample DOCX).
     */
    public void createStructuredDocx(
            Path targetDocx,
            String candidateName,
            String contactLine,
            String summary,
            List<String> experienceLines,
            List<String> skillsLines
    ) throws IOException {
        Files.createDirectories(targetDocx.getParent());
        try (XWPFDocument doc = new XWPFDocument()) {
            XWPFParagraph nameP = doc.createParagraph();
            nameP.setAlignment(ParagraphAlignment.LEFT);
            XWPFRun nameRun = nameP.createRun();
            nameRun.setText(candidateName);
            nameRun.setBold(true);
            nameRun.setFontSize(16);
            nameRun.setFontFamily("Calibri");

            if (contactLine != null && !contactLine.isBlank()) {
                XWPFParagraph contactP = doc.createParagraph();
                XWPFRun contactRun = contactP.createRun();
                contactRun.setText(contactLine);
                contactRun.setFontSize(10);
                contactRun.setFontFamily("Calibri");
                contactRun.setColor("475569");
            }

            addSectionHeader(doc, "PROFESSIONAL SUMMARY");
            addBodyParagraph(doc, summary);

            addSectionHeader(doc, "TECHNICAL SKILLS");
            for (String skill : skillsLines) {
                addBodyParagraph(doc, skill);
            }

            addSectionHeader(doc, "PROJECT EXPERIENCE");
            for (String exp : experienceLines) {
                addBodyParagraph(doc, exp);
            }

            try (OutputStream out = Files.newOutputStream(targetDocx)) {
                doc.write(out);
            }
        }
    }

    private void addSectionHeader(XWPFDocument doc, String title) {
        XWPFParagraph header = doc.createParagraph();
        header.setSpacingBefore(180);
        header.setSpacingAfter(60);
        XWPFRun run = header.createRun();
        run.setText(title);
        run.setBold(true);
        run.setFontSize(11);
        run.setFontFamily("Calibri");
        run.setColor("1E3A8A");
    }

    private void addBodyParagraph(XWPFDocument doc, String text) {
        if (text == null || text.isBlank()) return;
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingAfter(60);
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setFontSize(10);
        run.setFontFamily("Calibri");
    }

    private List<XWPFParagraph> collectAllParagraphs(XWPFDocument doc) {
        List<XWPFParagraph> list = new ArrayList<>(doc.getParagraphs());
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    list.addAll(cell.getParagraphs());
                }
            }
        }
        return list;
    }

    /**
     * Overwrites the first run with the full text while preserving its exact font, size, bold, italic, and color,
     * and clears subsequent runs so the paragraph keeps its original styling intact.
     */
    private void overwriteParagraphRunsPreservingStyle(XWPFParagraph paragraph, String newText) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs == null || runs.isEmpty()) {
            XWPFRun run = paragraph.createRun();
            run.setText(newText, 0);
            return;
        }
        XWPFRun firstRun = runs.get(0);
        firstRun.setText(newText, 0);
        for (int i = 1; i < runs.size(); i++) {
            runs.get(i).setText("", 0);
        }
    }

    private boolean isLikelyRoleHeading(String line) {
        return line.contains("|") && !line.contains(": ") && line.length() < 80 && !line.startsWith("•") && !line.startsWith("-");
    }

    private String normalize(String input) {
        return input == null ? "" : input.replaceAll("\\s+", " ").trim();
    }
}
