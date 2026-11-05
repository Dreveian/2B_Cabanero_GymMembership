package com.scc.model;

public record ActivityLog(int id, int userId, String username, String actionType, String description, String timestamp) {
}