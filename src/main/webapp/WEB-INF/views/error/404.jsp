<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Không tìm thấy trang">
  <div class="text-center py-5">
    <h1 class="display-3 fw-bold">404</h1>
    <p class="lead">Trang bạn tìm không tồn tại.</p>
    <a class="btn btn-success" href="${pageContext.request.contextPath}/">Về trang chủ</a>
  </div>
</t:layout>
