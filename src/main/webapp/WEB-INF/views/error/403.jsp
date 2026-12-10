<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Không có quyền truy cập">
  <div class="text-center py-5">
    <h1 class="display-3 fw-bold">403</h1>
    <p class="lead">Bạn không có quyền truy cập, hoặc phiên làm việc đã hết hạn. Hãy tải lại trang và thử lại.</p>
    <a class="btn btn-success" href="${pageContext.request.contextPath}/">Về trang chủ</a>
  </div>
</t:layout>
