package com.scc.model;

public record MembershipPlan(int planId, String planName, double price, int durationDays, String status) {
}