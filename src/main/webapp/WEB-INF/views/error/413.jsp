<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Tệp tải lên quá lớn">
  <div class="text-center py-5">
    <h1 class="h3">Tệp tải lên quá lớn</h1>
    <p>Vui lòng quay lại biểu mẫu và chọn tệp nhỏ hơn giới hạn được ghi bên cạnh ô tải lên.</p>
    <c:choose>
      <c:when test="${not empty sessionScope.currentUser}">
        <a class="btn btn-primary" href="${pageContext.request.contextPath}${sessionScope.currentUser.homePath}">Về trang của tôi</a>
      </c:when>
      <c:otherwise>
        <a class="btn btn-success" href="${pageContext.request.contextPath}/">Về trang chủ</a>
      </c:otherwise>
    </c:choose>
  </div>
</t:layout>
