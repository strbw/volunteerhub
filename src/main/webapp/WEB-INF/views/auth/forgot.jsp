<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Quên mật khẩu">
  <div class="row justify-content-center"><div class="col-md-5 vh-auth-panel">
    <h1 class="mb-3">Quên mật khẩu</h1>
    <p class="text-muted">Nhập email đã đăng ký, chúng tôi sẽ gửi liên kết đặt lại mật khẩu (hiệu lực 30 phút).</p>
    <form method="post" action="${pageContext.request.contextPath}/auth/forgot">
      <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
      <div class="mb-3"><label class="form-label">Email</label>
        <input type="email" name="email" class="form-control" required autofocus></div>
      <button class="btn btn-success w-100">Gửi liên kết</button>
    </form>
    <p class="mt-3 text-center"><a href="${pageContext.request.contextPath}/auth/login">Quay lại đăng nhập</a></p>
  </div></div>
</t:layout>
