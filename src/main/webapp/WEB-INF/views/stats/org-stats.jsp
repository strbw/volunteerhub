<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Thống kê tổ chức">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <div>
      <h1 class="h3 mb-1">Thống kê hoạt động tổ chức</h1>
      <p class="text-muted small mb-0">Theo dõi kết quả chiến dịch, tỷ lệ điểm danh tình nguyện viên và thu - chi.</p>
    </div>
    <div class="d-flex flex-wrap gap-2">
      <a class="btn btn-outline-success btn-sm" href="${ctx}/org/reports/export?type=campaigns">Xuất CSV chiến dịch</a>
      <a class="btn btn-outline-primary btn-sm" href="${ctx}/org/reports/export?type=finance">Xuất CSV thu - chi</a>
      <button class="btn btn-outline-secondary btn-sm" type="button" onclick="window.print()">In / Lưu PDF</button>
    </div>
  </div>

  <div class="row g-3 mb-4">
    <div class="col-6 col-lg-3">
      <div class="card h-100"><div class="card-body">
        <div class="text-muted small">Số chiến dịch</div>
        <div class="fs-4 fw-bold mt-1"><c:out value="${stats.totalCampaigns}" /></div>
        <div class="small text-muted">Thuộc tổ chức của bạn</div>
      </div></div>
    </div>
    <div class="col-6 col-lg-3">
      <div class="card h-100"><div class="card-body">
        <div class="text-muted small">Tỷ lệ điểm danh</div>
        <div class="fs-4 fw-bold mt-1"><c:out value="${stats.attendanceRatePercent}" />%</div>
        <div class="small text-muted">
          <c:out value="${stats.totalAttendedVolunteers}" /> / <c:out value="${stats.totalApprovedVolunteers}" /> TNV đã duyệt
        </div>
      </div></div>
    </div>
    <div class="col-6 col-lg-3">
      <div class="card h-100"><div class="card-body">
        <div class="text-muted small">Tổng thu xác nhận</div>
        <div class="fs-4 fw-bold text-success mt-1"><fmt:formatNumber value="${stats.totalConfirmedDonations}" pattern="#,##0" /> đ</div>
        <div class="small text-muted">Tổng chi: <fmt:formatNumber value="${stats.totalExpenses}" pattern="#,##0" /> đ</div>
      </div></div>
    </div>
    <div class="col-6 col-lg-3">
      <div class="card h-100"><div class="card-body">
        <div class="text-muted small">Số dư hiện tại</div>
        <div class="fs-4 fw-bold mt-1"><fmt:formatNumber value="${stats.totalBalance}" pattern="#,##0" /> đ</div>
        <div class="small text-muted">Chênh lệch thu - chi</div>
      </div></div>
    </div>
  </div>

  <section class="card mb-4"><div class="card-body">
    <h2 class="h5 mb-3">Thu - chi theo tháng (6 tháng gần nhất)</h2>
    <div style="height: 280px;">
      <canvas id="monthlyFinanceChart"
              data-labels="<c:out value='${chartMonthLabels}'/>"
              data-donations="<c:out value='${chartDonations}'/>"
              data-expenses="<c:out value='${chartExpenses}'/>"></canvas>
    </div>
  </div></section>

  <section class="card"><div class="card-body">
    <h2 class="h5 mb-3">Kết quả từng chiến dịch</h2>
    <c:choose>
      <c:when test="${empty stats.campaignRows}">
        <p class="text-muted mb-0">Tổ chức chưa có chiến dịch nào.</p>
      </c:when>
      <c:otherwise>
        <div class="table-responsive">
          <table class="table table-hover align-middle mb-0">
            <thead>
              <tr>
                <th>Chiến dịch</th>
                <th>Trạng thái</th>
                <th>TNV (Duyệt/Cần)</th>
                <th>Điểm danh</th>
                <th>Tổng thu / Mục tiêu</th>
                <th>Tổng chi</th>
                <th>Số dư</th>
                <th>Xuất CSV</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach items="${stats.campaignRows}" var="r">
                <tr>
                  <td>#<c:out value="${r.campaignId}" /> — <c:out value="${r.title}" /></td>
                  <td><span class="badge text-bg-secondary"><c:out value="${campVn[r.status]}" /></span></td>
                  <td><c:out value="${r.approvedVolunteers}" /> / <c:out value="${r.quota}" /></td>
                  <td><c:out value="${r.attendedVolunteers}" /> (<c:out value="${r.attendanceRatePercent}" />%)</td>
                  <td class="text-nowrap">
                    <span class="text-success fw-semibold"><fmt:formatNumber value="${r.totalConfirmed}" pattern="#,##0" /> đ</span>
                    <c:if test="${r.goalAmount > 0}">
                      <div class="small text-muted">/ <fmt:formatNumber value="${r.goalAmount}" pattern="#,##0" /> đ (<c:out value="${r.progressPercent}" />%)</div>
                    </c:if>
                  </td>
                  <td class="text-danger text-nowrap"><fmt:formatNumber value="${r.totalExpense}" pattern="#,##0" /> đ</td>
                  <td class="fw-semibold text-nowrap"><fmt:formatNumber value="${r.balance}" pattern="#,##0" /> đ</td>
                  <td class="text-nowrap">
                    <a class="btn btn-outline-success btn-sm" href="${ctx}/org/reports/export?type=registrations&amp;campaignId=${r.campaignId}">TNV</a>
                    <a class="btn btn-outline-primary btn-sm" href="${ctx}/org/reports/export?type=finance&amp;campaignId=${r.campaignId}">Thu-chi</a>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </div>
      </c:otherwise>
    </c:choose>
  </div></section>

  <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js"></script>
  <script src="${ctx}/assets/js/stats.js?v=20261209"></script>
</t:layout>
