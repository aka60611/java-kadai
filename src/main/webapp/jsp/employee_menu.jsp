<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

<!DOCTYPE html>
<html lang="ja">
<head>
    <meta charset="UTF-8">
    <title>従業員メニュー</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<div class="container">
    <h1>従業員メニュー</h1>
    <p>ようこそ, ${user.username}さん</p>

    <!-- 成功メッセージ表示 -->
    <c:if test="${not empty sessionScope.successMessage}">
        <p class="success-message">
            <c:out value="${sessionScope.successMessage}" />
        </p>
        <c:remove var="successMessage" scope="session" />
    </c:if>

    <!-- 出勤・退勤ボタン -->
    <div class="button-group">
        <form action="attendance" method="post" style="display:inline;">
            <input type="hidden" name="action" value="check_in">
            <input type="submit" value="🟢 出勤" class="button check-in">
        </form>
        <form action="attendance" method="post" style="display:inline;">
            <input type="hidden" name="action" value="check_out">
            <input type="submit" value="🔴 退勤" class="button check-out">
        </form>
    </div>

    <!-- 勤怠履歴テーブル -->
    <h2>あなたの勤怠履歴</h2>
    <table>
        <thead>
            <tr>
                <th>出勤時刻</th>
                <th>退勤時刻</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach var="att" items="${attendanceRecords}">
                <tr>
                    <td>🟢 ${att.formattedCheckInTime}</td>
                    <td>
                        <c:choose>
                            <c:when test="${att.checkOutTime != null}">
                                🔴 ${att.formattedCheckOutTime}
                            </c:when>
                            <c:otherwise>-</c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>

            <c:if test="${empty attendanceRecords}">
                <tr>
                    <td colspan="2">勤怠記録がありません。</td>
                </tr>
            </c:if>
        </tbody>
    </table>

    <!-- 今月の勤務時間と残業時間表示 -->
    <h2>今月の勤務サマリー</h2>
    <table>
        <tr>
            <th>勤務時間</th>
            <td>${totalWorkHours}時間${totalWorkMinutesRemainder}分</td>
        </tr>
        <tr>
            <th>残業時間</th>
            <td>${totalOvertimeHours}時間${totalOvertimeMinutesRemainder}分</td>
        </tr>
    </table>

    <!-- ログアウトボタン -->
    <div class="button-group">
        <a href="logout" class="button secondary">ログアウト</a>
    </div>
</div>
</body>
</html>