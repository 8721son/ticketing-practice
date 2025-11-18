package com.freegrow.ticketingpractice.service;

import com.freegrow.ticketingpractice.config.QueueProperties;
import com.freegrow.ticketingpractice.dto.QueueStatusDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@Service
public class QueueService {
    private static final Logger log = LoggerFactory.getLogger(QueueService.class);
    private final QueueProperties queueProperties;
    private final Queue<String> waitingQueue = new ConcurrentLinkedQueue<>();
    private final Map<String, LocalDateTime> activeUsers = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> waitingUsers = new ConcurrentHashMap<>();

    public QueueService(QueueProperties queueProperties) {
        this.queueProperties = queueProperties;
    }

    /**
     * 사용자를 대기열에 추가
     */
    public synchronized QueueStatusDto addToQueue(String userId) {
        log.info("[addToQueue] userId={}, activeUsers={}, waitingQueue={}",
                userId, activeUsers.size(), waitingQueue.size());

        // 이미 활성 사용자인 경우
        if (activeUsers.containsKey(userId)) {
            log.info("[addToQueue] 이미 활성 사용자: {}", userId);
            return new QueueStatusDto(userId, 0, waitingQueue.size(), true, "이미 입장하셨습니다.");
        }

        // 이미 대기열에 있는 경우
        if (waitingQueue.contains(userId)) {
            log.info("[addToQueue] 이미 대기열에 있음: {}", userId);
            return getQueueStatus(userId);
        }

        // 활성 사용자 수가 제한보다 적으면 바로 입장
        if (activeUsers.size() < queueProperties.getMaxActiveUsers()) {
            activeUsers.put(userId, LocalDateTime.now());
            log.info("[addToQueue] 바로 입장: {}, activeUsers={}", userId, activeUsers.size());
            return new QueueStatusDto(userId, 0, waitingQueue.size(), true, "입장 가능합니다!");
        }

        // 대기열에 추가
        waitingQueue.offer(userId);
        waitingUsers.put(userId, LocalDateTime.now());
        log.info("[addToQueue] 대기열 추가: {}, waitingQueue={}", userId, waitingQueue.size());
        return getQueueStatus(userId);
    }

    /**
     * 대기열 상태 조회
     */
    public QueueStatusDto getQueueStatus(String userId) {
        // 활성 사용자인 경우
        if (activeUsers.containsKey(userId)) {
            return new QueueStatusDto(userId, 0, waitingQueue.size(), true, "입장하셨습니다.");
        }

        // 대기열에서 위치 찾기
        int position = 1;
        for (String id : waitingQueue) {
            if (id.equals(userId)) {
                return new QueueStatusDto(
                        userId,
                        position,
                        waitingQueue.size(),
                        false,
                        "대기 중입니다. 잠시만 기다려주세요."
                );
            }
            position++;
        }

        // 대기열에도 없는 경우
        return new QueueStatusDto(userId, -1, waitingQueue.size(), false, "대기열에 등록되지 않았습니다.");
    }

    /**
     * 대기열에서 다음 사용자를 활성 사용자로 이동
     */
    public synchronized void processQueue() {
        log.info("[processQueue] activeUsers={}, maxActiveUsers={}, waitingQueue={}",
                activeUsers.size(), queueProperties.getMaxActiveUsers(), waitingQueue.size());

        while (activeUsers.size() < queueProperties.getMaxActiveUsers() && !waitingQueue.isEmpty()) {
            String nextUserId = waitingQueue.poll();
            if (nextUserId != null) {
                activeUsers.put(nextUserId, LocalDateTime.now());
                waitingUsers.remove(nextUserId);
                log.info("[processQueue] 대기열→활성 이동: {}, activeUsers={}", nextUserId, activeUsers.size());
            }
        }
    }

    /**
     * Heartbeat 업데이트 - 세션 유지
     */
    public synchronized void updateHeartbeat(String userId) {
        if (activeUsers.containsKey(userId)) {
            activeUsers.put(userId, LocalDateTime.now());
            log.debug("[updateHeartbeat] 활성 사용자: {}", userId);
        } else if (waitingUsers.containsKey(userId)) {
            waitingUsers.put(userId, LocalDateTime.now());
            log.debug("[updateHeartbeat] 대기열 사용자: {}", userId);
        } else {
            log.warn("[updateHeartbeat] 등록되지 않은 사용자: {}", userId);
        }
    }

    /**
     * 사용자 세션 종료 (로그아웃 또는 타임아웃)
     */
    public synchronized void removeUser(String userId) {
        activeUsers.remove(userId);
        waitingQueue.remove(userId);
        waitingUsers.remove(userId);
        processQueue(); // 대기열에서 다음 사용자 처리
    }

    /**
     * 타임아웃된 세션 정리
     */
    public synchronized void cleanupExpiredSessions() {
        LocalDateTime now = LocalDateTime.now();
        log.info("[cleanupExpiredSessions] 시작 - activeUsers={}, waitingUsers={}",
                activeUsers.size(), waitingUsers.size());

        // 활성 사용자 타임아웃 체크
        int removedActive = 0;
        var iterator1 = activeUsers.entrySet().iterator();
        while (iterator1.hasNext()) {
            var entry = iterator1.next();
            LocalDateTime loginTime = entry.getValue();
            long secondsPassed = java.time.Duration.between(loginTime, now).getSeconds();
            if (secondsPassed > queueProperties.getSessionTimeout()) {
                log.info("[cleanupExpiredSessions] 활성 사용자 타임아웃: userId={}, 경과시간={}초",
                        entry.getKey(), secondsPassed);
                iterator1.remove();
                removedActive++;
            }
        }

        // 대기열 사용자 타임아웃 체크
        int removedWaiting = 0;
        var iterator2 = waitingUsers.entrySet().iterator();
        while (iterator2.hasNext()) {
            var entry = iterator2.next();
            String userId = entry.getKey();
            LocalDateTime loginTime = entry.getValue();
            long secondsPassed = java.time.Duration.between(loginTime, now).getSeconds();
            if (secondsPassed > queueProperties.getSessionTimeout()) {
                log.info("[cleanupExpiredSessions] 대기열 사용자 타임아웃: userId={}, 경과시간={}초",
                        userId, secondsPassed);
                waitingQueue.remove(userId);
                iterator2.remove();
                removedWaiting++;
            }
        }

        log.info("[cleanupExpiredSessions] 완료 - 활성제거={}, 대기제거={}", removedActive, removedWaiting);
        processQueue(); // 대기열에서 다음 사용자 처리
    }

    /**
     * 현재 대기열 정보 조회
     */
    public Map<String, Object> getQueueInfo() {
        return Map.of(
                "activeUsers", activeUsers.size(),
                "maxActiveUsers", queueProperties.getMaxActiveUsers(),
                "waitingUsers", waitingQueue.size()
        );
    }
}