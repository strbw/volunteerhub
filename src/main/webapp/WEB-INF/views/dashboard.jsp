<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Trang của tôi">
  <h3 class="mb-3">Xin chào, <c:out value="${sessionScope.currentUser.fullName}" /></h3>
  <p class="text-muted">Vai trò: <span class="badge text-bg-secondary"><c:out value="${sessionScope.currentUser.role}" /></span></p>
  <c:if test="${sessionScope.currentUser.role == 'ADMIN'}">
    <div class="d-flex flex-wrap gap-2">
      <a class="btn btn-primary" href="${pageContext.request.contextPath}/admin/users">Quản lý người dùng</a>
      <a class="btn btn-success" href="${pageContext.request.contextPath}/admin/campaigns">Duyệt chiến dịch</a>
    </div>
  </c:if>
  <c:if test="${sessionScope.currentUser.role == 'ORG'}">
    <div class="d-flex flex-wrap gap-2">
      <a class="btn btn-success" href="${pageContext.request.contextPath}/org/campaigns">Quản lý chiến dịch của tôi</a>
      <a class="btn btn-outline-success" href="${pageContext.request.contextPath}/org/campaigns/create">+ Tạo chiến dịch mới</a>
    </div>
  </c:if>
  <c:if test="${sessionScope.currentUser.role == 'VOLUNTEER'}">
    <div class="alert alert-info">Các chức năng đăng ký hoạt động của tình nguyện viên sẽ được bổ sung ở tuần 5.</div>
  </c:if>
</t:layout>
