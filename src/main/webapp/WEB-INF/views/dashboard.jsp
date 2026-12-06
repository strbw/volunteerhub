<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Trang của tôi">
  <h1 class="mb-3">Xin chào, <c:out value="${sessionScope.currentUser.fullName}" /></h1>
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
  <c:if test="${sessionScope.currentUser.role != 'ADMIN'}">
    <div class="alert alert-info">Chọn chức năng bên dưới để theo dõi và quản lý quyên góp.</div>
  </c:if>

  <div class="d-flex flex-wrap gap-2 mt-3">
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/account/donations">Quyên góp của tôi</a>
    <c:if test="${sessionScope.currentUser.role == 'ADMIN' || sessionScope.currentUser.role == 'ORG'}">
      <a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/${sessionScope.currentUser.role == 'ADMIN' ? 'admin' : 'org'}/donations">Quản lý quyên góp</a>
      <a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/${sessionScope.currentUser.role == 'ADMIN' ? 'admin' : 'org'}/expenses">Quản lý khoản chi</a>
    </c:if>
  </div>
</t:layout>
