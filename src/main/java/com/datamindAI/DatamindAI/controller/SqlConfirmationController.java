
package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.dto.SqlConfirmationRequest;
import com.datamindAI.DatamindAI.service.DatabaseAgentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sql")
@RequiredArgsConstructor
public class SqlConfirmationController {

    private final DatabaseAgentService databaseAgentService;

    @PostMapping("/confirm")
    public ResponseEntity<String> confirm(@RequestBody SqlConfirmationRequest request) {
        String result = databaseAgentService.confirmSqlOperation("user", request.sessionId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/cancel")
    public ResponseEntity<String> cancel(@RequestBody SqlConfirmationRequest request) {
        String result = databaseAgentService.cancelSqlOperation("user", request.sessionId());
        return ResponseEntity.ok(result);
    }
}
