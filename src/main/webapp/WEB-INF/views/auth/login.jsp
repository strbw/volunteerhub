<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Đăng nhập">
  <div class="row justify-content-center">
    <div class="col-md-5 vh-auth-panel">
      <h1 class="mb-3">Đăng nhập</h1>
      <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}" /></div></c:if>
      <form method="post" action="${pageContext.request.contextPath}/auth/login">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <div class="mb-3">
          <label class="form-label">Email</label>
          <input type="email" name="email" class="form-control" value="<c:out value='${email}'/>" required autofocus>
        </div>
        <div class="mb-3">
          <label class="form-label">Mật khẩu</label>
          <input type="password" name="password" class="form-control" required>
        </div>
        <button type="submit" class="btn btn-success w-100">Đăng nhập</button>
      </form>
      <p class="mt-3 text-center"><a href="${pageContext.request.contextPath}/auth/forgot">Quên mật khẩu?</a></p>
      <p class="text-center">Chưa có tài khoản? <a href="${pageContext.request.contextPath}/auth/register">Đăng ký</a></p>
    </div>
  </div>
</t:layout>
