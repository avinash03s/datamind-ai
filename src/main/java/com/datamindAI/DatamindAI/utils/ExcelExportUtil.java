
package com.datamindAI.DatamindAI.utils;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class ExcelExportUtil {

    public static byte[] generateExcel(
            List<Map<String, Object>> records) throws IOException {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Exported Data");

            if (records == null || records.isEmpty()) {
                Row row = sheet.createRow(0);
                row.createCell(0).setCellValue("No records found");

            } else {
                // Create column headers
                Row headerRow = sheet.createRow(0);

                List<String> columns =
                        records.get(0).keySet().stream().toList();

                for (int i = 0; i < columns.size(); i++) {
                    headerRow.createCell(i)
                            .setCellValue(columns.get(i));
                }

                // Create data rows
                for (int i = 0; i < records.size(); i++) {

                    Row dataRow = sheet.createRow(i + 1);

                    Map<String, Object> record = records.get(i);

                    for (int j = 0; j < columns.size(); j++) {

                        Object value = record.get(columns.get(j));

                        dataRow.createCell(j)
                                .setCellValue(
                                        value == null
                                                ? ""
                                                : value.toString()
                                );
                    }
                }

                // Adjust column widths
                for (int i = 0; i < columns.size(); i++) {
                    sheet.autoSizeColumn(i);
                }
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();
        }
    }
}
