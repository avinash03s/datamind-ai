
package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.service.ExportFileStorageService;
import com.datamindAI.DatamindAI.service.ExportFileStorageService.StoredExport;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/export")
public class FileExportController {

    private final ExportFileStorageService storageService;

    public FileExportController(
            ExportFileStorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping("/download/{exportId}")
    public ResponseEntity<byte[]> downloadFile(
            @PathVariable UUID exportId) {

        StoredExport file = storageService.get(exportId, "system");

        String format = file.format().toUpperCase();

        String extension = switch (format) {
            case "PDF" -> "pdf";
            case "XLSX" -> "xlsx";
            case "CSV" -> "csv";
            case "TXT" -> "txt";
            case "SQL" -> "sql";
            default -> "bin";
        };

        String fileName = file.fileName();

        // Ensure the downloaded filename has the correct extension.
        if (fileName == null || fileName.isBlank()) {
            fileName = "datamind_export." + extension;
        } else {
            fileName = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");

            if (!fileName.toLowerCase().endsWith("." + extension)) {
                fileName = fileName.replaceFirst("\\.[^.]+$", "");
                fileName += "." + extension;
            }
        }

        // Validate the PDF signature before returning PDF content.
        if ("PDF".equals(format)) {
            byte[] data = file.data();

            if (data.length < 5 ||
                    data[0] != '%' ||
                    data[1] != 'P' ||
                    data[2] != 'D' ||
                    data[3] != 'F' ||
                    data[4] != '-') {

                return ResponseEntity.internalServerError().build();
            }
        }

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + fileName + "\""
                )
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .contentType(getMediaType(format))
                .contentLength(file.data().length)
                .body(file.data());
    }

    private MediaType getMediaType(String format) {

        return switch (format) {
            case "PDF" -> MediaType.APPLICATION_PDF;

            case "XLSX" -> MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );

            case "CSV" -> MediaType.parseMediaType("text/csv");

            case "TXT", "SQL" -> MediaType.TEXT_PLAIN;

            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
