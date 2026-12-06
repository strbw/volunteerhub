<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Đặt lại mật khẩu">
  <div class="row justify-content-center"><div class="col-md-5 vh-auth-panel">
    <h1 class="mb-3">Đặt lại mật khẩu</h1>
    <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}" /></div></c:if>
    <c:choose>
      <c:when test="${not empty token}">
        <form method="post" action="${pageContext.request.contextPath}/auth/reset">
          <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="token" value="<c:out value='${token}'/>">
          <div class="mb-3"><label class="form-label">Mật khẩu mới (từ 8 ký tự, có chữ và số)</label>
            <input type="password" name="password" class="form-control" required></div>
          <div class="mb-3"><label class="form-label">Nhập lại mật khẩu mới</label>
            <input type="password" name="confirm" class="form-control" required></div>
          <button class="btn btn-success w-100">Đặt lại mật khẩu</button>
        </form>
      </c:when>
      <c:otherwise>
        <a class="btn btn-outline-success" href="${pageContext.request.contextPath}/auth/forgot">Yêu cầu liên kết mới</a>
      </c:otherwise>
    </c:choose>
  </div></div>
</t:layout>
