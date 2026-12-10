<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Đăng ký">
  <div class="row justify-content-center">
    <div class="col-md-6 vh-auth-panel">
      <h1 class="mb-3">Đăng ký tài khoản</h1>
      <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}" /></div></c:if>
      <form method="post" action="${pageContext.request.contextPath}/auth/register">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <div class="mb-3">
          <label class="form-label d-block">Bạn là</label>
          <div class="form-check form-check-inline">
            <input class="form-check-input" type="radio" name="role" id="rv" value="VOLUNTEER" ${role != 'ORG' ? 'checked' : ''}>
            <label class="form-check-label" for="rv">Tình nguyện viên</label>
          </div>
          <div class="form-check form-check-inline">
            <input class="form-check-input" type="radio" name="role" id="ro" value="ORG" ${role == 'ORG' ? 'checked' : ''}>
            <label class="form-check-label" for="ro">Tổ chức (cần Admin duyệt)</label>
          </div>
        </div>
        <div class="mb-3" id="orgBox" style="display:none">
          <label class="form-label">Tên tổ chức</label>
          <input type="text" name="orgName" class="form-control" value="<c:out value='${orgName}'/>">
        </div>
        <div class="mb-3">
          <label class="form-label">Họ và tên</label>
          <input type="text" name="fullName" class="form-control" value="<c:out value='${fullName}'/>" required>
        </div>
        <div class="mb-3">
          <label class="form-label">Email</label>
          <input type="email" name="email" class="form-control" value="<c:out value='${email}'/>" required>
        </div>
        <div class="mb-3">
          <label class="form-label">Số điện thoại (không bắt buộc)</label>
          <input type="text" name="phone" class="form-control" value="<c:out value='${phone}'/>">
        </div>
        <div class="mb-3">
          <label class="form-label">Mật khẩu (từ 8 ký tự, có chữ và số)</label>
          <input type="password" name="password" class="form-control" required>
        </div>
        <div class="mb-3">
          <label class="form-label">Nhập lại mật khẩu</label>
          <input type="password" name="confirm" class="form-control" required>
        </div>
        <button type="submit" class="btn btn-success w-100">Đăng ký</button>
      </form>
    </div>
  </div>
  <script>
    (function () {
      var box = document.getElementById('orgBox');
      function sync() { box.style.display = document.getElementById('ro').checked ? 'block' : 'none'; }
      document.getElementById('rv').addEventListener('change', sync);
      document.getElementById('ro').addEventListener('change', sync);
      sync();
    })();
  </script>
</t:layout>
