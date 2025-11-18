package com.freegrow.ticketingpractice.dto;

public class QueueStatusDto {
    private String userId;
    private int position;           // 대기 순번
    private int totalWaiting;       // 전체 대기 인원
    private boolean canEnter;       // 입장 가능 여부
    private String message;

    public QueueStatusDto(String userId, int position, int totalWaiting, boolean canEnter, String message) {
        this.userId = userId;
        this.position = position;
        this.totalWaiting = totalWaiting;
        this.canEnter = canEnter;
        this.message = message;
    }

    // Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public int getTotalWaiting() {
        return totalWaiting;
    }

    public void setTotalWaiting(int totalWaiting) {
        this.totalWaiting = totalWaiting;
    }

    public boolean isCanEnter() {
        return canEnter;
    }

    public void setCanEnter(boolean canEnter) {
        this.canEnter = canEnter;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}