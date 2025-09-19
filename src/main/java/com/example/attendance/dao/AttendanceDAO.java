package com.example.attendance.dao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import com.example.attendance.dto.Attendance;

public class AttendanceDAO {
    // スレッドセーフなリストを使用（簡易的なDB代替）
    private static final List<Attendance> attendanceRecords = new CopyOnWriteArrayList<>();

    // 出勤時刻を記録
    public void checkIn(String userId) {
        Attendance attendance = new Attendance(userId);
        attendance.setCheckInTime(LocalDateTime.now());
        attendanceRecords.add(attendance);
    }

    // 退勤時刻を記録（チェックアウトしていない最新の出勤記録にセット）
    public void checkOut(String userId) {
        attendanceRecords.stream()
            .filter(att -> userId.equals(att.getUserId()) && att.getCheckOutTime() == null)
            .findFirst()
            .ifPresent(att -> att.setCheckOutTime(LocalDateTime.now()));
    }

    // 指定ユーザーの勤怠全記録を返す
    public List<Attendance> findByUserId(String userId) {
        return attendanceRecords.stream()
            .filter(att -> userId.equals(att.getUserId()))
            .collect(Collectors.toList());
    }

    // 全勤怠記録を返す
    public List<Attendance> findAll() {
        return new ArrayList<>(attendanceRecords);
    }

    // 指定ユーザーと期間でフィルタリングした勤怠記録を返す
    public List<Attendance> findFilteredRecords(String userId, LocalDate startDate, LocalDate endDate) {
        return attendanceRecords.stream()
            .filter(att -> (userId == null || userId.isEmpty() || att.getUserId().equals(userId)))
            .filter(att -> (startDate == null || (att.getCheckInTime() != null && !att.getCheckInTime().toLocalDate().isBefore(startDate))))
            .filter(att -> (endDate == null || (att.getCheckInTime() != null && !att.getCheckInTime().toLocalDate().isAfter(endDate))))
            .collect(Collectors.toList());
    }

    // 指定ユーザーの月別勤務時間（時間単位）を返す
    public Map<YearMonth, Long> getMonthlyWorkingHours(String userId) {
        return attendanceRecords.stream()
            .filter(att -> userId == null || userId.isEmpty() || att.getUserId().equals(userId))
            .filter(att -> att.getCheckInTime() != null && att.getCheckOutTime() != null)
            // 勤務時間を時間単位で合計
            .collect(Collectors.groupingBy(
                att -> YearMonth.from(att.getCheckInTime()),
                Collectors.summingLong(att -> ChronoUnit.HOURS.between(att.getCheckInTime(), att.getCheckOutTime()))
            ));
    }

    // 指定ユーザーの月別出勤回数を返す
    public Map<YearMonth, Long> getMonthlyCheckInCounts(String userId) {
        return attendanceRecords.stream()
            .filter(att -> userId == null || userId.isEmpty() || att.getUserId().equals(userId))
            .filter(att -> att.getCheckInTime() != null)
            .collect(Collectors.groupingBy(
                att -> YearMonth.from(att.getCheckInTime()),
                Collectors.counting()
            ));
    }

    // 管理者用：勤怠記録を手動で追加
    public void addManualAttendance(String userId, LocalDateTime checkIn, LocalDateTime checkOut) {
        Attendance newRecord = new Attendance(userId);
        newRecord.setCheckInTime(checkIn);
        newRecord.setCheckOutTime(checkOut);
        attendanceRecords.add(newRecord);
    }

    // 管理者用：勤怠記録の手動更新
    public boolean updateManualAttendance(String userId, LocalDateTime oldCheckIn, LocalDateTime oldCheckOut, LocalDateTime newCheckIn, LocalDateTime newCheckOut) {
        for (int i = 0; i < attendanceRecords.size(); i++) {
            Attendance att = attendanceRecords.get(i);
            if (att.getUserId().equals(userId) &&
                att.getCheckInTime().equals(oldCheckIn) && (att.getCheckOutTime() == null ? oldCheckOut == null : att.getCheckOutTime().equals(oldCheckOut))) {
                att.setCheckInTime(newCheckIn);
                att.setCheckOutTime(newCheckOut);
                return true;
            }
        }
        return false;
    }

    // 管理者用：勤怠記録の手動削除
    public boolean deleteManualAttendance(String userId, LocalDateTime checkIn, LocalDateTime checkOut) {
        return attendanceRecords.removeIf(att ->
            att.getUserId().equals(userId) &&
            att.getCheckInTime().equals(checkIn) &&
            (att.getCheckOutTime() == null ? checkOut == null : att.getCheckOutTime().equals(checkOut))
        );
    }

    // 追加メソッド：指定ユーザー・期間の合計勤務時間（分）
    public long getTotalWorkMinutesByUserIdAndPeriod(String userId, LocalDate startDate, LocalDate endDate) {
        return attendanceRecords.stream()
            .filter(att -> att.getUserId().equals(userId))
            .filter(att -> att.getCheckInTime() != null)
            .filter(att -> !att.getCheckInTime().toLocalDate().isBefore(startDate))
            .filter(att -> !att.getCheckInTime().toLocalDate().isAfter(endDate))
            .mapToLong(Attendance::getWorkMinutes)
            .sum();
    }

    // 追加メソッド：指定ユーザー・期間の合計残業時間（分）
    public long getTotalOvertimeMinutesByUserIdAndPeriod(String userId, LocalDate startDate, LocalDate endDate) {
        return attendanceRecords.stream()
            .filter(att -> att.getUserId().equals(userId))
            .filter(att -> att.getCheckInTime() != null)
            .filter(att -> !att.getCheckInTime().toLocalDate().isBefore(startDate))
            .filter(att -> !att.getCheckInTime().toLocalDate().isAfter(endDate))
            .mapToLong(Attendance::getOvertimeMinutes)
            .sum();
    }
}