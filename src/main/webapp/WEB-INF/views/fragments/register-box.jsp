<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%-- Nhúng vào trang chi tiết chiến dịch: <jsp:include page="/WEB-INF/views/fragments/register-box.jsp" />
     Dùng ${param.id} (id trên URL /campaigns/detail?id=) nên không phụ thuộc tên attribute của B. --%>
<c:if test="${empty campaign or campaign.status == 'APPROVED' or campaign.status == 'ONGOING'}">
<div class="card my-3"><div class="card-body">
  <h6 class="card-title">Tham gia làm tình nguyện viên</h6>
  <c:choose>
    <c:when test="${empty sessionScope.currentUser}">
      <a class="btn btn-success" href="${ctx}/auth/login">Đăng nhập để đăng ký tham gia</a>
    </c:when>
    <c:when test="${sessionScope.currentUser.role == 'VOLUNTEER'}">
      <form method="post" action="${ctx}/volunteer/register" class="d-inline">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <input type="hidden" name="campaignId" value="<c:out value='${param.id}'/>">
        <button class="btn btn-success">Đăng ký tham gia</button>
      </form>
      <a class="btn btn-outline-secondary" href="${ctx}/volunteer/registrations">Hoạt động của tôi</a>
    </c:when>
    <c:otherwise><span class="text-muted small">Chỉ tài khoản tình nguyện viên mới đăng ký tham gia được.</span></c:otherwise>
  </c:choose>
</div></div>
</c:if>
