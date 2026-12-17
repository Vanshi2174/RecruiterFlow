package com.recruitflow;

import com.recruitflow.integration.document.DocxResumeProcessor;
import com.recruitflow.integration.document.PdfResumeProcessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentProcessingTest {

    @Test
    void rewritesDocxPreservingStructureAndConvertsToPdf(@TempDir Path tempDir) throws Exception {
        DocxResumeProcessor docxProcessor = new DocxResumeProcessor();
        PdfResumeProcessor pdfProcessor = new PdfResumeProcessor();

        Path originalDocx = tempDir.resolve("original.docx");
        docxProcessor.createStructuredDocx(
                originalDocx,
                "Jane Doe",
                "jane@example.com | Dallas, TX",
                "Original Java developer summary.",
                List.of("Acme Corp | Java Engineer: Built REST APIs with Spring Boot."),
                List.of("Skills: Java, Spring Boot, MySQL")
        );

        Path tailoredDocx = tempDir.resolve("tailored.docx");
        docxProcessor.rewritePreservingStyles(
                originalDocx,
                tailoredDocx,
                "Tailored Java 17 and Kafka Architect summary.",
                List.of("Acme Corp | Java Engineer: Built Kafka event-driven REST APIs with Spring Boot."),
                List.of("Skills: Java 17, Spring Boot, Kafka, MySQL")
        );

        var extracted = docxProcessor.extractStructure(tailoredDocx);
        assertThat(extracted.summary()).contains("Tailored Java 17 and Kafka");
        assertThat(extracted.experienceParagraphs().get(0)).contains("Kafka event-driven");

        Path outPdf = tempDir.resolve("tailored.pdf");
        pdfProcessor.renderDocxToPdf(tailoredDocx, outPdf);
        assertThat(Files.exists(outPdf)).isTrue();
        assertThat(Files.size(outPdf)).isGreaterThan(500);

        List<String> pdfLines = pdfProcessor.extractLines(outPdf);
        assertThat(String.join(" ", pdfLines)).contains("Jane Doe", "Kafka event-driven");
    }
}
