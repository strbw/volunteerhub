<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Hồ sơ cá nhân">
  <h3 class="mb-4">Hồ sơ cá nhân</h3>
  <div class="row g-4">
    <div class="col-md-4 text-center">
      <c:choose>
        <c:when test="${not empty profile.avatar}">
          <img src="${ctx}/files/${profile.avatar}" class="rounded-circle mb-3" style="width:150px;height:150px;object-fit:cover" alt="Ảnh đại diện">
        </c:when>
        <c:otherwise>
          <div class="rounded-circle bg-secondary text-white d-inline-flex align-items-center justify-content-center mb-3"
               style="width:150px;height:150px;font-size:3rem"><c:out value="${fn:substring(profile.fullName,0,1)}" /></div>
        </c:otherwise>
      </c:choose>
      <%-- Form upload: đặt CSRF token trên URL vì body là multipart --%>
      <form method="post" enctype="multipart/form-data"
            action="${ctx}/account/avatar?_csrf=<c:out value='${sessionScope.csrfToken}'/>">
        <input type="file" name="avatar" accept="image/png,image/jpeg" class="form-control form-control-sm mb-2" required>
        <button class="btn btn-outline-success btn-sm">Đổi ảnh (JPG/PNG, tối đa 2MB)</button>
      </form>
    </div>
    <div class="col-md-8">
      <form method="post" action="${ctx}/account/profile">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <div class="mb-3"><label class="form-label">Email (không đổi được)</label>
          <input class="form-control" value="<c:out value='${profile.email}'/>" disabled></div>
        <div class="mb-3"><label class="form-label">Họ và tên</label>
          <input name="fullName" class="form-control" value="<c:out value='${profile.fullName}'/>" required></div>
        <div class="mb-3"><label class="form-label">Số điện thoại</label>
          <input name="phone" class="form-control" value="<c:out value='${profile.phone}'/>"></div>
        <button class="btn btn-success">Lưu hồ sơ</button>
        <a class="btn btn-outline-secondary" href="${ctx}/account/password">Đổi mật khẩu</a>
      </form>
    </div>
  </div>
</t:layout>
