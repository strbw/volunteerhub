<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Thống kê quản trị">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <div>
      <h1 class="h3 mb-1">Thống kê toàn hệ thống</h1>
      <p class="text-muted small mb-0">Tổng quan chiến dịch, tình nguyện viên và dòng tiền thu - chi trên hệ thống.</p>
    </div>
    <div class="d-flex flex-wrap gap-2">
      <a class="btn btn-outline-success btn-sm" href="${ctx}/admin/reports/export?type=campaigns">Xuất CSV chiến dịch</a>
      <a class="btn btn-outline-primary btn-sm" href="${ctx}/admin/reports/export?type=finance">Xuất CSV thu - chi</a>
      <button class="btn btn-outline-secondary btn-sm" type="button" onclick="window.print()">In / Lưu PDF</button>
    </div>
  </div>

  <div class="row g-3 mb-4">
    <div class="col-6 col-lg-3">
      <div class="card h-100"><div class="card-body">
        <div class="text-muted small">Tổng chiến dịch</div>
        <div class="fs-4 fw-bold mt-1"><c:out value="${stats.totalCampaigns}" /></div>
        <div class="small text-muted"><c:out value="${stats.totalOrganizations}" /> tổ chức đã duyệt</div>
      </div></div>
    </div>
    <div class="col-6 col-lg-3">
      <div class="card h-100"><div class="card-body">
        <div class="text-muted small">Tình nguyện viên</div>
        <div class="fs-4 fw-bold mt-1"><c:out value="${stats.totalVolunteers}" /></div>
        <div class="small text-muted">
          <c:out value="${stats.totalApprovedRegistrations}" /> lượt duyệt · <c:out value="${stats.totalAttendedRegistrations}" /> điểm danh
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
        <div class="text-muted small">Tổng số dư</div>
        <div class="fs-4 fw-bold mt-1"><fmt:formatNumber value="${stats.totalBalance}" pattern="#,##0" /> đ</div>
        <div class="small text-muted">Tính trên toàn bộ chiến dịch</div>
      </div></div>
    </div>
  </div>

  <div class="row g-4 mb-4">
    <div class="col-lg-8">
      <section class="card h-100"><div class="card-body">
        <h2 class="h5 mb-3">Thu - chi theo tháng (6 tháng gần nhất)</h2>
        <div style="height: 280px;">
          <canvas id="monthlyFinanceChart"
                  data-labels="<c:out value='${chartMonthLabels}'/>"
                  data-donations="<c:out value='${chartDonations}'/>"
                  data-expenses="<c:out value='${chartExpenses}'/>"></canvas>
        </div>
      </div></section>
    </div>
    <div class="col-lg-4">
      <section class="card h-100"><div class="card-body">
        <h2 class="h5 mb-3">Chiến dịch theo trạng thái</h2>
        <div style="height: 220px;">
          <canvas id="campaignStatusChart"
                  data-labels="<c:out value='${chartStatusLabels}'/>"
                  data-counts="<c:out value='${chartStatusCounts}'/>"></canvas>
        </div>
        <div class="mt-3 d-flex flex-wrap gap-2 small">
          <c:forEach items="${stats.statusCounts}" var="s">
            <span class="badge text-bg-light border text-dark">
              <c:out value="${s.label}" />: <strong><c:out value="${s.count}" /></strong>
            </span>
          </c:forEach>
        </div>
      </div></section>
    </div>
  </div>

  <section class="card"><div class="card-body">
    <h2 class="h5 mb-3">Chi tiết theo chiến dịch</h2>
    <c:choose>
      <c:when test="${empty stats.campaignRows}">
        <p class="text-muted mb-0">Chưa có chiến dịch nào.</p>
      </c:when>
      <c:otherwise>
        <div class="table-responsive">
          <table class="table table-hover align-middle mb-0">
            <thead>
              <tr>
                <th>Chiến dịch</th>
                <th>Tổ chức</th>
                <th>Trạng thái</th>
                <th>TNV (Duyệt/Cần)</th>
                <th>Điểm danh</th>
                <th>Tổng thu</th>
                <th>Tổng chi</th>
                <th>Số dư</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach items="${stats.campaignRows}" var="r">
                <tr>
                  <td>#<c:out value="${r.campaignId}" /> — <c:out value="${r.title}" /></td>
                  <td><c:out value="${r.orgName}" /></td>
                  <td><span class="badge text-bg-secondary"><c:out value="${campVn[r.status]}" /></span></td>
                  <td><c:out value="${r.approvedVolunteers}" /> / <c:out value="${r.quota}" /></td>
                  <td><c:out value="${r.attendedVolunteers}" /> (<c:out value="${r.attendanceRatePercent}" />%)</td>
                  <td class="text-success text-nowrap"><fmt:formatNumber value="${r.totalConfirmed}" pattern="#,##0" /> đ</td>
                  <td class="text-danger text-nowrap"><fmt:formatNumber value="${r.totalExpense}" pattern="#,##0" /> đ</td>
                  <td class="fw-semibold text-nowrap"><fmt:formatNumber value="${r.balance}" pattern="#,##0" /> đ</td>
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
