package com.example.attendance.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.example.attendance.dao.AttendanceDAO;
import com.example.attendance.dto.Attendance;
import com.example.attendance.dto.User;

@WebServlet("/attendance")
public class AttendanceServlet extends HttpServlet {
    private final AttendanceDAO attendanceDAO = new AttendanceDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        HttpSession session = req.getSession(false);
        User user = (User) session.getAttribute("user");

        if (user == null) {
            resp.sendRedirect("login.jsp");
            return;
        }

        String message = (String) session.getAttribute("successMessage");
        if (message != null) {
            req.setAttribute("successMessage", message);
            session.removeAttribute("successMessage");
        }

        if ("export_csv".equals(action) && "admin".equals(user.getRole())) {
            exportCsv(req, resp);
        } else if ("filter".equals(action) && "admin".equals(user.getRole())) {
            String filterUserId = req.getParameter("filterUserId");
            String startDateStr = req.getParameter("startDate");
            String endDateStr = req.getParameter("endDate");

            LocalDate startDate = null;
            LocalDate endDate = null;
            try {
                if (startDateStr != null && !startDateStr.isEmpty()) {
                    startDate = LocalDate.parse(startDateStr);
                }
                if (endDateStr != null && !endDateStr.isEmpty()) {
                    endDate = LocalDate.parse(endDateStr);
                }
            } catch (DateTimeParseException e) {
                req.setAttribute("errorMessage", "日付の形式が不正です。");
            }

            List<Attendance> filteredRecords = attendanceDAO.findFilteredRecords(filterUserId, startDate, endDate);
            req.setAttribute("allAttendanceRecords", filteredRecords);

            Map<String, Long> totalMinutesByUser = filteredRecords.stream()
                    .collect(Collectors.groupingBy(
                            Attendance::getUserId,
                            Collectors.summingLong(Attendance::getWorkMinutes)
                    ));
            // 分→時間（切り捨て）
            Map<String, Integer> totalHoursByUser = totalMinutesByUser.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> (int)(e.getValue() / 60)
                    ));
            req.setAttribute("totalHoursByUser", totalHoursByUser);

            Map<String, Long> totalOvertimeMinutesByUser = filteredRecords.stream()
                    .collect(Collectors.groupingBy(
                            Attendance::getUserId,
                            Collectors.summingLong(Attendance::getOvertimeMinutes)
                    ));
            // 分→時間（切り捨て）
            Map<String, Integer> totalOvertimeHoursByUser = totalOvertimeMinutesByUser.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> (int)(e.getValue() / 60)
                    ));
            req.setAttribute("totalOvertimeHoursByUser", totalOvertimeHoursByUser);

            req.setAttribute("monthlyWorkingHours", attendanceDAO.getMonthlyWorkingHours(filterUserId));
            req.setAttribute("monthlyCheckInCounts", attendanceDAO.getMonthlyCheckInCounts(filterUserId));

            RequestDispatcher rd = req.getRequestDispatcher("/jsp/admin_menu.jsp");
            rd.forward(req, resp);

        } else {
            if ("admin".equals(user.getRole())) {
                List<Attendance> allRecords = attendanceDAO.findAll();
                req.setAttribute("allAttendanceRecords", allRecords);

                Map<String, Long> totalMinutesByUser = allRecords.stream()
                        .collect(Collectors.groupingBy(
                                Attendance::getUserId,
                                Collectors.summingLong(Attendance::getWorkMinutes)
                        ));
                Map<String, Integer> totalHoursByUser = totalMinutesByUser.entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> (int)(e.getValue() / 60)
                        ));
                req.setAttribute("totalHoursByUser", totalHoursByUser);

                Map<String, Long> totalOvertimeMinutesByUser = allRecords.stream()
                        .collect(Collectors.groupingBy(
                                Attendance::getUserId,
                                Collectors.summingLong(Attendance::getOvertimeMinutes)
                        ));
                Map<String, Integer> totalOvertimeHoursByUser = totalOvertimeMinutesByUser.entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> (int)(e.getValue() / 60)
                        ));
                req.setAttribute("totalOvertimeHoursByUser", totalOvertimeHoursByUser);

                req.setAttribute("monthlyWorkingHours", attendanceDAO.getMonthlyWorkingHours(null));
                req.setAttribute("monthlyCheckInCounts", attendanceDAO.getMonthlyCheckInCounts(null));

                RequestDispatcher rd = req.getRequestDispatcher("/jsp/admin_menu.jsp");
                rd.forward(req, resp);
            } else {
                // 従業員メニュー
                List<Attendance> attendanceRecords = attendanceDAO.findByUserId(user.getUsername());
                req.setAttribute("attendanceRecords", attendanceRecords);

                // 今月の勤務時間と残業時間
                LocalDate now = LocalDate.now();
                LocalDate firstDayOfMonth = now.withDayOfMonth(1);
                LocalDate lastDayOfMonth = now.withDayOfMonth(now.lengthOfMonth());

                List<Attendance> thisMonthRecords = attendanceRecords.stream()
                        .filter(att -> att.getCheckInTime() != null)
                        .filter(att -> {
                            LocalDate checkInDate = att.getCheckInTime().toLocalDate();
                            return !checkInDate.isBefore(firstDayOfMonth) && !checkInDate.isAfter(lastDayOfMonth);
                        })
                        .collect(Collectors.toList());

                long totalWorkMinutes = thisMonthRecords.stream()
                        .mapToLong(Attendance::getWorkMinutes)
                        .sum();

                long totalOvertimeMinutes = thisMonthRecords.stream()
                        .mapToLong(Attendance::getOvertimeMinutes)
                        .sum();

                // 小数点切り捨て時間計算
                int totalWorkHours = (int)(totalWorkMinutes / 60);
                int totalOvertimeHours = (int)(totalOvertimeMinutes / 60);

                long totalWorkMinutesRemainder = totalWorkMinutes % 60;
                long totalOvertimeMinutesRemainder = totalOvertimeMinutes % 60;

                req.setAttribute("totalWorkHours", totalWorkHours);
                req.setAttribute("totalWorkMinutesRemainder", totalWorkMinutesRemainder);
                req.setAttribute("totalOvertimeHours", totalOvertimeHours);
                req.setAttribute("totalOvertimeMinutesRemainder", totalOvertimeMinutesRemainder);

                req.setAttribute("user", user);

                // 勤怠サマリー（自分のみ）
                req.setAttribute("totalHoursByUser", Map.of(user.getUsername(), totalWorkHours));
                req.setAttribute("totalOvertimeHoursByUser", Map.of(user.getUsername(), totalOvertimeHours));

                RequestDispatcher rd = req.getRequestDispatcher("/jsp/employee_menu.jsp");
                rd.forward(req, resp);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = (User) session.getAttribute("user");
        if (user == null) {
            resp.sendRedirect("login.jsp");
            return;
        }
        String action = req.getParameter("action");
        if ("check_in".equals(action)) {
            attendanceDAO.checkIn(user.getUsername());
            session.setAttribute("successMessage", "出勤を記録しました。");
        } else if ("check_out".equals(action)) {
            attendanceDAO.checkOut(user.getUsername());
            session.setAttribute("successMessage", "退勤を記録しました。");
        } else if ("add_manual".equals(action) && "admin".equals(user.getRole())) {
            String userId = req.getParameter("userId");
            String checkInStr = req.getParameter("checkInTime");
            String checkOutStr = req.getParameter("checkOutTime");
            try {
                LocalDateTime checkIn = LocalDateTime.parse(checkInStr);
                LocalDateTime checkOut = (checkOutStr != null && !checkOutStr.isEmpty())
                        ? LocalDateTime.parse(checkOutStr)
                        : null;
                attendanceDAO.addManualAttendance(userId, checkIn, checkOut);
                session.setAttribute("successMessage", "勤怠記録を手動で追加しました。");
            } catch (DateTimeParseException e) {
                session.setAttribute("errorMessage", "日付/時刻の形式が不正です。");
            }
        } else if ("update_manual".equals(action) && "admin".equals(user.getRole())) {
            String userId = req.getParameter("userId");
            LocalDateTime oldCheckIn = LocalDateTime.parse(req.getParameter("oldCheckInTime"));
            LocalDateTime oldCheckOut = (req.getParameter("oldCheckOutTime") != null && !req.getParameter("oldCheckOutTime").isEmpty())
                    ? LocalDateTime.parse(req.getParameter("oldCheckOutTime"))
                    : null;
            LocalDateTime newCheckIn = LocalDateTime.parse(req.getParameter("newCheckInTime"));
            LocalDateTime newCheckOut = (req.getParameter("newCheckOutTime") != null && !req.getParameter("newCheckOutTime").isEmpty())
                    ? LocalDateTime.parse(req.getParameter("newCheckOutTime"))
                    : null;
            if (attendanceDAO.updateManualAttendance(userId, oldCheckIn, oldCheckOut, newCheckIn, newCheckOut)) {
                session.setAttribute("successMessage", "勤怠記録を手動で更新しました。");
            } else {
                session.setAttribute("errorMessage", "勤怠記録の更新に失敗しました。");
            }
        } else if ("delete_manual".equals(action) && "admin".equals(user.getRole())) {
            String userId = req.getParameter("userId");
            LocalDateTime checkIn = LocalDateTime.parse(req.getParameter("checkInTime"));
            LocalDateTime checkOut = (req.getParameter("checkOutTime") != null && !req.getParameter("checkOutTime").isEmpty())
                    ? LocalDateTime.parse(req.getParameter("checkOutTime"))
                    : null;
            if (attendanceDAO.deleteManualAttendance(userId, checkIn, checkOut)) {
                session.setAttribute("successMessage", "勤怠記録を削除しました。");
            } else {
                session.setAttribute("errorMessage", "勤怠記録の削除に失敗しました。");
            }
        }
        if ("admin".equals(user.getRole())) {
            resp.sendRedirect("attendance?action=filter&filterUserId=" +
                    (req.getParameter("filterUserId") != null ? req.getParameter("filterUserId") : "") +
                    "&startDate=" + (req.getParameter("startDate") != null ? req.getParameter("startDate") : "") +
                    "&endDate=" + (req.getParameter("endDate") != null ? req.getParameter("endDate") : ""));
        } else {
            resp.sendRedirect("attendance");
        }
    }

    private void exportCsv(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"attendance_records.csv\"");
        PrintWriter writer = resp.getWriter();
        writer.append("User ID,Check-in Time,Check-out Time,Total Work Hours,Overtime Hours\n");

        String filterUserId = req.getParameter("filterUserId");
        String startDateStr = req.getParameter("startDate");
        String endDateStr = req.getParameter("endDate");
        LocalDate startDate = null;
        LocalDate endDate = null;
        try {
            if (startDateStr != null && !startDateStr.isEmpty()) {
                startDate = LocalDate.parse(startDateStr);
            }
            if (endDateStr != null && !endDateStr.isEmpty()) {
                endDate = LocalDate.parse(endDateStr);
            }
        } catch (DateTimeParseException e) {
            System.err.println("Invalid date format for CSV export: " + e.getMessage());
        }

        List<Attendance> records = attendanceDAO.findFilteredRecords(filterUserId, startDate, endDate);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        for (Attendance record : records) {
            int totalHours = (int) (record.getWorkMinutes() / 60);
            int overtimeHours = (int) (record.getOvertimeMinutes() / 60);

            writer.append(String.format("%s,%s,%s,%d時間,%d時間\n",
                    record.getUserId(),
                    record.getCheckInTime() != null ? record.getCheckInTime().format(formatter) : "",
                    record.getCheckOutTime() != null ? record.getCheckOutTime().format(formatter) : "",
                    totalHours,
                    overtimeHours));
        }
        writer.flush();
    }
}
