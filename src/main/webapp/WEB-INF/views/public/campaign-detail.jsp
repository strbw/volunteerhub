<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="${campaign.title}">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <a class="btn btn-outline-secondary btn-sm" href="${ctx}/campaigns">&larr; Quay lại danh sách chiến dịch</a>
    <a class="btn btn-outline-primary btn-sm" href="${ctx}/campaigns/finance?id=${campaign.id}">Xem sao kê thu – chi công khai</a>
  </div>

  <div class="row g-4">
    <div class="col-lg-8">
      <div class="card shadow-sm">
        <div class="card-body">
          <div class="d-flex flex-wrap gap-2 mb-2">
            <span class="badge text-bg-primary"><c:out value="${campaign.categoryName}" /></span>
            <c:choose>
              <c:when test="${campaign.status == 'APPROVED'}"><span class="badge text-bg-success">Sắp diễn ra (APPROVED)</span></c:when>
              <c:when test="${campaign.status == 'ONGOING'}"><span class="badge text-bg-info">Đang diễn ra (ONGOING)</span></c:when>
              <c:otherwise><span class="badge text-bg-secondary">Đã hoàn thành (COMPLETED)</span></c:otherwise>
            </c:choose>
          </div>

          <h2 class="card-title mb-3"><c:out value="${campaign.title}" /></h2>

          <div class="row g-2 small text-muted mb-4">
            <div class="col-md-6"><strong>Tổ chức:</strong> <c:out value="${campaign.orgName}" /></div>
            <div class="col-md-6"><strong>Địa điểm:</strong> <c:out value="${campaign.location}" /></div>
            <div class="col-md-6">
              <strong>Bắt đầu:</strong>
              <fmt:formatDate value="${campaign.startDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
            </div>
            <div class="col-md-6">
              <strong>Kết thúc:</strong>
              <fmt:formatDate value="${campaign.endDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
            </div>
            <div class="col-md-6">
              <strong>Số tình nguyện viên cần:</strong> <c:out value="${campaign.quota}" /> người
            </div>
            <div class="col-md-6">
              <strong>Mục tiêu quyên góp:</strong>
              <fmt:formatNumber value="${campaign.goalAmount}" type="number" groupingUsed="true" /> đ
            </div>
          </div>

          <h5>Mô tả chiến dịch</h5>
          <c:choose>
            <c:when test="${not empty campaign.description}">
              <p class="mb-0" style="white-space: pre-line;"><c:out value="${campaign.description}" /></p>
            </c:when>
            <c:otherwise>
              <p class="text-muted mb-0">Chưa có mô tả chi tiết cho chiến dịch này.</p>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </div>

    <div class="col-lg-4">
      <%-- Nút đăng ký tham gia (khách / tình nguyện viên / tổ chức đều có thông báo phù hợp) --%>
      <jsp:include page="/WEB-INF/views/fragments/register-box.jsp" />
      <c:choose>
        <c:when test="${hasDonateFragment}">
          <jsp:include page="/WEB-INF/views/fragments/donate-form.jsp" />
        </c:when>
        <c:otherwise>
          <div class="card shadow-sm">
            <div class="card-body">
              <h5 class="card-title">Quyên góp cho chiến dịch</h5>
              <p class="text-muted small mb-0">
                Khu vực form quyên góp, tiến độ tổng thu và danh sách nhà hảo tâm (module M3) sẽ tự động hiển thị tại đây sau khi tích hợp.
              </p>
            </div>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </div>
</t:layout>
