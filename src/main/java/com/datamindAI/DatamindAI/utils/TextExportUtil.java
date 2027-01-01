package com.datamindAI.DatamindAI.utils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class TextExportUtil {

    public static byte[] generateTxt(
            List<Map<String, Object>> records) {

        StringBuilder content = new StringBuilder();

        content.append("DataMind AI - Database Export\n");
        content.append("====================================\n\n");

        if (records == null || records.isEmpty()) {

            content.append("No records found.\n");

        } else {

            List<String> columns =
                    records.get(0).keySet().stream().toList();

            // Add column headings
            content.append(String.join(" | ", columns));
            content.append("\n");

            content.append("------------------------------------\n");

            // Add database records
            for (Map<String, Object> record : records) {

                for (int i = 0; i < columns.size(); i++) {

                    String column = columns.get(i);

                    Object value = record.get(column);

                    content.append(
                            value == null ? "" : value.toString()
                    );

                    if (i < columns.size() - 1) {
                        content.append(" | ");
                    }
                }

                content.append("\n");
            }
        }

        return content.toString().getBytes(StandardCharsets.UTF_8);
    }
}
