
package com.datamindAI.DatamindAI.utils;

import com.opencsv.CSVWriter;

import java.io.StringWriter;
import java.util.List;
import java.util.Map;

public class CsvExportUtil {

    public static byte[] generateCsv(
            List<Map<String, Object>> records) {

        try (StringWriter stringWriter = new StringWriter();
             CSVWriter csvWriter = new CSVWriter(stringWriter)) {

            if (records == null || records.isEmpty()) {
                csvWriter.writeNext(new String[]{"No records found"});
            } else {

                // Extract column names
                List<String> columns =
                        records.get(0).keySet().stream().toList();

                // Write CSV header
                csvWriter.writeNext(columns.toArray(new String[0]));

                // Write database records
                for (Map<String, Object> record : records) {

                    String[] row = new String[columns.size()];

                    for (int i = 0; i < columns.size(); i++) {

                        Object value = record.get(columns.get(i));

                        row[i] = value == null
                                ? ""
                                : value.toString();
                    }

                    csvWriter.writeNext(row);
                }
            }

            return stringWriter.toString().getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to generate CSV file.", e
            );
        }
    }
}
