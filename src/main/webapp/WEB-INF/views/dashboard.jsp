<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Trang của tôi">
  <h1 class="mb-3">Xin chào, <c:out value="${sessionScope.currentUser.fullName}" /></h1>
  <p class="text-muted">Vai trò: <span class="badge text-bg-secondary"><c:out value="${sessionScope.currentUser.role}" /></span></p>
  <c:if test="${sessionScope.currentUser.role == 'ADMIN'}">
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/admin/users">Quản lý người dùng</a>
  </c:if>
  <c:if test="${sessionScope.currentUser.role != 'ADMIN'}">
    <div class="alert alert-info">Các chức năng của vai trò này sẽ được bổ sung ở module M2, M3.</div>
  </c:if>
</t:layout>
