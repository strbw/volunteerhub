<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Tệp tải lên quá lớn">
  <div class="text-center py-5">
    <h1 class="h3">Tệp tải lên quá lớn</h1>
    <p>Vui lòng quay lại biểu mẫu và chọn tệp nhỏ hơn giới hạn được ghi bên cạnh ô tải lên.</p>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}${sessionScope.currentUser.homePath}">Về trang của tôi</a>
  </div>
</t:layout>
