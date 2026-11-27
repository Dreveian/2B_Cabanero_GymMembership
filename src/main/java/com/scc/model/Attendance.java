package com.scc.model;

public record Attendance(int attendanceId, int memberId, String memberName, String checkIn, String checkOut) {
}