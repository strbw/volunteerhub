<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Đổi mật khẩu">
  <div class="row justify-content-center"><div class="col-md-5">
    <h1 class="mb-3">Đổi mật khẩu</h1>
    <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}" /></div></c:if>
    <form method="post" action="${pageContext.request.contextPath}/account/password">
      <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
      <div class="mb-3"><label class="form-label">Mật khẩu hiện tại</label>
        <input type="password" name="current" class="form-control" required></div>
      <div class="mb-3"><label class="form-label">Mật khẩu mới (từ 8 ký tự, có chữ và số)</label>
        <input type="password" name="password" class="form-control" required></div>
      <div class="mb-3"><label class="form-label">Nhập lại mật khẩu mới</label>
        <input type="password" name="confirm" class="form-control" required></div>
      <button class="btn btn-success">Đổi mật khẩu</button>
      <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/account/profile">Hủy</a>
    </form>
  </div></div>
</t:layout>
