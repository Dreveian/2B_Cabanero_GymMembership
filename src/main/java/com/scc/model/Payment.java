package com.scc.model;

public record Payment(int paymentId, String memberName, String planName, double amount,
                      String startDate, String endDate, String paymentDate, String processedBy) {
}