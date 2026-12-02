<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Trang chủ">
  <section class="p-5 mb-4 rounded-3 vh-hero text-white">
    <h1 class="display-6 fw-bold">Cùng nhau lan tỏa yêu thương</h1>
    <p class="lead mb-0">Tham gia chiến dịch thiện nguyện, quyên góp minh bạch, theo dõi từng khoản thu - chi.</p>
  </section>

  <h4 class="mb-3">Lĩnh vực hoạt động</h4>
  <div class="mb-4">
    <c:forEach var="cat" items="${categories}">
      <span class="badge rounded-pill text-bg-success me-1 mb-1 fs-6 fw-normal"><c:out value="${cat.name}" /></span>
    </c:forEach>
    <c:if test="${empty categories}"><span class="text-muted">Chưa có danh mục.</span></c:if>
  </div>

  <h4 class="mb-3">Chiến dịch nổi bật</h4>
  <div class="row g-3">
    <c:forEach var="c" items="${campaigns}">
      <div class="col-md-6 col-lg-4">
        <div class="card h-100 shadow-sm">
          <div class="card-body">
            <span class="badge text-bg-primary mb-2"><c:out value="${c.categoryName}" /></span>
            <h5 class="card-title"><c:out value="${c.title}" /></h5>
            <p class="card-text text-muted small mb-1">Địa điểm: <c:out value="${c.location}" /></p>
            <p class="card-text text-muted small mb-1">
              Bắt đầu: <fmt:formatDate value="${c.startDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
            </p>
            <p class="card-text small mb-0">
              Mục tiêu: <strong><fmt:formatNumber value="${c.goalAmount}" type="number" groupingUsed="true" /> đ</strong>
              &middot; Cần <strong><c:out value="${c.quota}" /></strong> tình nguyện viên
            </p>
          </div>
        </div>
      </div>
    </c:forEach>
    <c:if test="${empty campaigns}">
      <div class="col-12"><div class="alert alert-info">Chưa có chiến dịch nào được công khai.</div></div>
    </c:if>
  </div>
</t:layout>
