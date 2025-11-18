package com.freegrow.ticketingpractice.controller;

import com.freegrow.ticketingpractice.dto.QueueStatusDto;
import com.freegrow.ticketingpractice.service.QueueService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/queue")
public class QueueController {
    private final QueueService queueService;

    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    /**
     * 대기열 진입
     */
    @PostMapping("/enter")
    public ResponseEntity<QueueStatusDto> enterQueue(@RequestBody(required = false) Map<String, String> request) {
        String userId = null;

        if (request != null && request.containsKey("userId")) {
            userId = request.get("userId");
        }

        // userId가 null이거나 빈 문자열이면 새로 생성
        if (userId == null || userId.trim().isEmpty()) {
            userId = UUID.randomUUID().toString();
        }

        QueueStatusDto status = queueService.addToQueue(userId);
        return ResponseEntity.ok(status);
    }

    /**
     * 대기 순번 확인
     */
    @GetMapping("/status/{userId}")
    public ResponseEntity<QueueStatusDto> getStatus(@PathVariable String userId) {
        QueueStatusDto status = queueService.getQueueStatus(userId);
        return ResponseEntity.ok(status);
    }

    /**
     * 대기열에서 나가기 (로그아웃)
     */
    @DeleteMapping("/leave/{userId}")
    public ResponseEntity<String> leaveQueue(@PathVariable String userId) {
        queueService.removeUser(userId);
        return ResponseEntity.ok("대기열에서 나가셨습니다.");
    }

    /**
     * 전체 대기열 정보 조회
     */
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getQueueInfo() {
        Map<String, Object> info = queueService.getQueueInfo();
        return ResponseEntity.ok(info);
    }

    /**
     * Heartbeat - 세션 유지
     */
    @PostMapping("/heartbeat/{userId}")
    public ResponseEntity<String> heartbeat(@PathVariable String userId) {
        queueService.updateHeartbeat(userId);
        return ResponseEntity.ok("OK");
    }
}