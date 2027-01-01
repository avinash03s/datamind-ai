
package com.datamindAI.DatamindAI.utils;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class PdfExportUtil {

    public static byte[] generatePdf(
            List<Map<String, Object>> records) throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            try (PDPageContentStream content =
                         new PDPageContentStream(document, page)) {

                float margin = 40;
                float y = 780;

                PDType1Font font =
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA);

                PDType1Font boldFont =
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

                // Document title
                content.beginText();
                content.setFont(boldFont, 16);
                content.newLineAtOffset(margin, y);
                content.showText("DataMind AI - Database Export");
                content.endText();

                y -= 35;

                if (records == null || records.isEmpty()) {

                    content.beginText();
                    content.setFont(font, 11);
                    content.newLineAtOffset(margin, y);
                    content.showText("No records found.");
                    content.endText();

                } else {

                    List<String> columns =
                            records.get(0).keySet().stream().toList();

                    // Write column headers
                    String header = String.join(" | ", columns);

                    content.beginText();
                    content.setFont(boldFont, 9);
                    content.newLineAtOffset(margin, y);
                    content.showText(
                            safeText(header, 100)
                    );
                    content.endText();

                    y -= 20;

                    // Write records
                    for (Map<String, Object> record : records) {

                        if (y < 50) {
                            break;
                        }

                        StringBuilder row = new StringBuilder();

                        for (String column : columns) {

                            Object value = record.get(column);

                            if (!row.isEmpty()) {
                                row.append(" | ");
                            }

                            row.append(
                                    value == null ? "" : value.toString()
                            );
                        }

                        content.beginText();
                        content.setFont(font, 8);
                        content.newLineAtOffset(margin, y);
                        content.showText(
                                safeText(row.toString(), 110)
                        );
                        content.endText();

                        y -= 15;
                    }
                }
            }

            document.save(outputStream);

            return outputStream.toByteArray();
        }
    }

    private static String safeText(String value, int maxLength) {

        String cleaned = value
                .replaceAll("[^\\x20-\\x7E]", "?");

        if (cleaned.length() > maxLength) {
            return cleaned.substring(0, maxLength) + "...";
        }

        return cleaned;
    }
}
