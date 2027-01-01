
package com.datamindAI.DatamindAI.tools;

import com.datamindAI.DatamindAI.dto.FileExportRequest;
import com.datamindAI.DatamindAI.service.ExportFileStorageService;
import com.datamindAI.DatamindAI.service.FileExportService;
import com.google.adk.tools.Annotations.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FileExportTool {

    private final FileExportService fileExportService;
    private final ExportFileStorageService exportFileStorageService;

    @Schema(
            name = "exportDatabaseData",
            description = """
        Generates and stores a downloadable database export file.
        Supported formats: PDF, XLSX, CSV, TXT, SQL.
        Default format: PDF.
        Source types: TABLE_DATA or QUERY_RESULT.
        Only export when explicitly requested.
        Never use datamind_app.
        """
    )
    public String exportDatabaseData(
            @Schema(name = "format",
                    description = "PDF, XLSX, CSV, TXT or SQL. Default PDF.")
            String format,

            @Schema(name = "sourceType",
                    description = "TABLE_DATA or QUERY_RESULT.")
            String sourceType,

            @Schema(name = "databaseName",
                    description = "Exact selected database name.")
            String databaseName,

            @Schema(name = "tableName",
                    description = "Table name for TABLE_DATA export.")
            String tableName,

            @Schema(name = "sqlQuery",
                    description = "SELECT query for QUERY_RESULT export.")
            String sqlQuery
    ) {

        try {
            String selectedFormat =
                    format == null || format.isBlank()
                            ? "PDF"
                            : format.trim().toUpperCase(Locale.ROOT);

            FileExportRequest request = new FileExportRequest(
                    selectedFormat,
                    sourceType,
                    databaseName,
                    tableName,
                    sqlQuery
            );

            byte[] fileData = fileExportService.exportFile(request);

            if (fileData == null || fileData.length == 0) {
                return "Export failed: No data was generated.";
            }

            // Verify that PDF output is actually a PDF document.
            if ("PDF".equals(selectedFormat)) {
                if (fileData.length < 5 ||
                        fileData[0] != '%' ||
                        fileData[1] != 'P' ||
                        fileData[2] != 'D' ||
                        fileData[3] != 'F' ||
                        fileData[4] != '-') {

                    return "Export failed: Generated content is not a valid PDF.";
                }
            }

            String extension = selectedFormat.toLowerCase(Locale.ROOT);

            String fileName = "datamind_export." + extension;

            UUID exportId = exportFileStorageService.store(
                    fileName,
                    selectedFormat,
                    fileData
            );

            return "EXPORT_READY"
                    + "|exportId=" + exportId
                    + "|fileName=" + fileName
                    + "|format=" + selectedFormat
                    + "|message=File generated successfully.";

        } catch (IOException | RuntimeException exception) {
            return "Export failed: " + exception.getMessage();
        }
    }
}
