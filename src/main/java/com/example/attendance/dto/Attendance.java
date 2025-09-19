package com.example.attendance.dto;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Attendance {
    private String userId;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;

    //デフォルトコンストラクタ（必須）
    public Attendance() {
    }

    // ユーザーID指定コンストラクタ
    public Attendance(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public void setCheckInTime(LocalDateTime checkInTime) {
        this.checkInTime = checkInTime;
    }

    public LocalDateTime getCheckOutTime() {
        return checkOutTime;
    }

    public void setCheckOutTime(LocalDateTime checkOutTime) {
        this.checkOutTime = checkOutTime;
    }

    // 勤務時間（分）を取得
    public long getWorkMinutes() {
        if (checkInTime == null || checkOutTime == null) {
            return 0;
        }
        return Duration.between(checkInTime, checkOutTime).toMinutes();
    }

    // 勤務時間を「X時間Y分」形式で表示
    public String getWorkHoursDisplay() {
        long minutes = getWorkMinutes();
        if (minutes == 0) {
            return "0時間0分";
        }
        long hours = minutes / 60;
        long mins = minutes % 60;
        return hours + "時間" + mins + "分";
    }

    // 残業時間（分）を取得（定時 17:00 以降）
    public long getOvertimeMinutes() {
        if (checkInTime == null || checkOutTime == null) {
            return 0;
        }

        LocalDate date = checkInTime.toLocalDate();
        LocalDateTime regularEnd = LocalDateTime.of(date, LocalTime.of(17, 0));
        LocalDateTime overtimeStart = checkInTime.isAfter(regularEnd) ? checkInTime : regularEnd;

        if (checkOutTime.isAfter(overtimeStart)) {
            return Duration.between(overtimeStart, checkOutTime).toMinutes();
        }
        return 0;
    }

    // 残業時間を「X時間Y分」形式で表示
    public String getOvertimeDisplay() {
        long minutes = getOvertimeMinutes();
        if (minutes < 1) {
            return "-";
        }
        long hours = minutes / 60;
        long mins = minutes % 60;
        return hours + "時間" + mins + "分";
    }

    // 残業時間の時間部分（切り捨て整数）
    public int getOvertimeHours() {
        return (int)(getOvertimeMinutes() / 60);
    }

    // 残業時間の分部分（60分未満）
    public int getOvertimeMinutesRemaining() {
        return (int)(getOvertimeMinutes() % 60);
    }

    // 出勤時刻のフォーマット済み文字列
    public String getFormattedCheckInTime() {
        if (checkInTime == null) return "-";
        return checkInTime.withNano(0).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    // 退勤時刻のフォーマット済み文字列
    public String getFormattedCheckOutTime() {
        if (checkOutTime == null) return "-";
        return checkOutTime.withNano(0).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
