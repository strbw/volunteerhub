<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="pageTitle" value="Công khai tài chính" />
<c:if test="${not empty report}">
  <c:set var="pageTitle">Tài chính: ${report.campaign.title}</c:set>
</c:if>
<t:layout title="${pageTitle}">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <div>
      <h1 class="h3 mb-1">
        <c:choose>
          <c:when test="${not empty report}">
            Công khai tài chính: <c:out value="${report.campaign.title}" />
          </c:when>
          <c:otherwise>Công khai tài chính chiến dịch</c:otherwise>
        </c:choose>
      </h1>
      <p class="text-muted small mb-0">Minh bạch toàn bộ khoản thu đã xác nhận, khoản chi và số dư của từng chiến dịch.</p>
    </div>
    <div class="d-flex gap-2">
      <c:if test="${not empty report}">
        <a class="btn btn-outline-secondary btn-sm" href="${ctx}/campaigns/detail?id=${report.campaign.id}">&larr; Chi tiết chiến dịch</a>
        <c:if test="${report.campaign.status == 'APPROVED' || report.campaign.status == 'ONGOING'}">
          <a class="btn btn-success btn-sm" href="${ctx}/donate?campaignId=${report.campaign.id}">Quyên góp ngay</a>
        </c:if>
      </c:if>
    </div>
  </div>

  <form method="get" action="${ctx}/campaigns/finance" class="row g-2 align-items-end mb-4">
    <div class="col-md-8">
      <label class="form-label" for="financeCampaignSelect">Chọn chiến dịch công khai</label>
      <select class="form-select" id="financeCampaignSelect" name="id" required>
        <option value="">-- Chọn chiến dịch --</option>
        <c:forEach items="${publicCampaigns}" var="c">
          <option value="${c.id}" ${report != null && report.campaign.id == c.id ? 'selected' : ''}>
            #<c:out value="${c.id}" /> — <c:out value="${c.title}" /> (<c:out value="${campVn[c.status]}" />)
          </option>
        </c:forEach>
      </select>
    </div>
    <div class="col-md-4">
      <button class="btn btn-primary" type="submit">Xem sao kê tài chính</button>
    </div>
  </form>

  <c:choose>
    <c:when test="${empty report}">
      <div class="alert alert-light border">
        Hãy chọn một chiến dịch ở trên (hoặc truy cập từ trang chi tiết chiến dịch) để xem tổng thu, tổng chi, số dư và bảng sao kê chi tiết.
      </div>
    </c:when>
    <c:otherwise>
      <div class="row g-3 mb-4">
        <div class="col-md-4">
          <div class="card h-100">
            <div class="card-body">
              <div class="text-muted small">Tổng thu đã xác nhận</div>
              <div class="fs-4 fw-bold text-success mt-1">
                <fmt:formatNumber value="${report.summary.totalConfirmed}" pattern="#,##0" /> đ
              </div>
              <div class="small text-muted mt-1"><c:out value="${report.summary.confirmedCount}" /> lượt quyên góp CONFIRMED</div>
            </div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="card h-100">
            <div class="card-body">
              <div class="text-muted small">Tổng chi đã ghi nhận</div>
              <div class="fs-4 fw-bold text-danger mt-1">
                <fmt:formatNumber value="${report.totalExpense}" pattern="#,##0" /> đ
              </div>
              <div class="small text-muted mt-1"><c:out value="${report.expenses.size()}" /> khoản chi</div>
            </div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="card h-100">
            <div class="card-body">
              <div class="text-muted small">Số dư còn lại</div>
              <div class="fs-4 fw-bold mt-1">
                <fmt:formatNumber value="${report.balance}" pattern="#,##0" /> đ
              </div>
              <div class="small text-muted mt-1">Trạng thái: <span class="badge text-bg-secondary"><c:out value="${campVn[report.campaign.status]}" /></span></div>
            </div>
          </div>
        </div>
      </div>

      <c:if test="${report.summary.goalAmount > 0}">
        <section class="card mb-4">
          <div class="card-body">
            <div class="d-flex flex-wrap justify-content-between align-items-baseline gap-2 mb-2">
              <h2 class="h6 mb-0">Tiến độ đạt mục tiêu quyên góp</h2>
              <span class="small text-muted">
                <strong><fmt:formatNumber value="${report.summary.totalConfirmed}" pattern="#,##0" /> đ</strong>
                / <fmt:formatNumber value="${report.summary.goalAmount}" pattern="#,##0" /> đ
                (<strong><c:out value="${report.summary.progressPercent}" />%</strong>)
              </span>
            </div>
            <div class="progress" role="progressbar"
                 aria-valuenow="${report.summary.progressBarPercent}" aria-valuemin="0" aria-valuemax="100"
                 style="height: 12px;">
              <div class="progress-bar bg-success" style="width: ${report.summary.progressBarPercent}%"></div>
            </div>
          </div>
        </section>
      </c:if>

      <section class="card mb-4">
        <div class="card-body">
          <h2 class="h5 mb-3">Biểu đồ tổng quan thu - chi</h2>
          <div style="max-height: 260px;">
            <canvas id="publicFinanceChart"
                    data-income="<c:out value='${report.summary.totalConfirmed}'/>"
                    data-expense="<c:out value='${report.totalExpense}'/>"
                    data-balance="<c:out value='${report.balance}'/>"></canvas>
          </div>
        </div>
      </section>

      <div class="row g-4">
        <div class="col-lg-6">
          <section class="card h-100">
            <div class="card-body">
              <h2 class="h5 mb-3">Sao kê khoản chi (<c:out value="${report.expenses.size()}" />)</h2>
              <c:choose>
                <c:when test="${empty report.expenses}">
                  <p class="text-muted mb-0">Chưa có khoản chi nào được ghi nhận cho chiến dịch này.</p>
                </c:when>
                <c:otherwise>
                  <div class="table-responsive">
                    <table class="table table-hover align-middle mb-0">
                      <thead>
                        <tr>
                          <th>Ngày chi</th>
                          <th>Nội dung</th>
                          <th class="text-end">Số tiền</th>
                        </tr>
                      </thead>
                      <tbody>
                        <c:forEach items="${report.expenses}" var="e">
                          <tr>
                            <td class="text-nowrap small">
                              <fmt:formatDate value="${e.spentDateAsDate}" pattern="dd/MM/yyyy" />
                            </td>
                            <td class="text-break"><c:out value="${e.title}" /></td>
                            <td class="text-end text-nowrap text-danger fw-semibold">
                              -<fmt:formatNumber value="${e.amount}" pattern="#,##0" /> đ
                            </td>
                          </tr>
                        </c:forEach>
                      </tbody>
                    </table>
                  </div>
                </c:otherwise>
              </c:choose>
            </div>
          </section>
        </div>

        <div class="col-lg-6">
          <section class="card h-100">
            <div class="card-body">
              <h2 class="h5 mb-3">Sao kê quyên góp đã xác nhận (<c:out value="${report.donors.size()}" />)</h2>
              <c:choose>
                <c:when test="${empty report.donors}">
                  <p class="text-muted mb-0">Chưa có khoản quyên góp nào được xác nhận cho chiến dịch này.</p>
                </c:when>
                <c:otherwise>
                  <div class="table-responsive">
                    <table class="table table-hover align-middle mb-0">
                      <thead>
                        <tr>
                          <th>Nhà hảo tâm</th>
                          <th>Lời nhắn</th>
                          <th class="text-end">Số tiền</th>
                        </tr>
                      </thead>
                      <tbody>
                        <c:forEach items="${report.donors}" var="d">
                          <tr>
                            <td>
                              <div class="fw-medium"><c:out value="${d.donorName}" /></div>
                              <div class="small text-muted">
                                <c:choose>
                                  <c:when test="${d.confirmedAtDate != null}">
                                    <fmt:formatDate value="${d.confirmedAtDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
                                  </c:when>
                                  <c:when test="${d.createdAtDate != null}">
                                    <fmt:formatDate value="${d.createdAtDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
                                  </c:when>
                                </c:choose>
                              </div>
                            </td>
                            <td class="text-break"><c:out value="${d.message}" /></td>
                            <td class="text-end text-nowrap text-success fw-semibold">
                              +<fmt:formatNumber value="${d.amount}" pattern="#,##0" /> đ
                            </td>
                          </tr>
                        </c:forEach>
                      </tbody>
                    </table>
                  </div>
                </c:otherwise>
              </c:choose>
            </div>
          </section>
        </div>
      </div>
    </c:otherwise>
  </c:choose>
  <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js"></script>
  <script src="${ctx}/assets/js/stats.js?v=20261209"></script>
</t:layout>
