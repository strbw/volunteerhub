<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Thông báo">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">Thông báo của tôi</h1>
    <c:if test="${not empty notifications}">
      <form method="post" action="${ctx}/account/notifications/read-all">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <button class="btn btn-outline-success btn-sm" type="submit">Đánh dấu tất cả đã đọc</button>
      </form>
    </c:if>
  </div>

  <c:choose>
    <c:when test="${empty notifications}">
      <div class="alert alert-light border">Bạn chưa có thông báo nào.</div>
    </c:when>
    <c:otherwise>
      <div class="list-group">
        <c:forEach items="${notifications}" var="n">
          <div class="list-group-item d-flex flex-wrap justify-content-between align-items-center gap-2 ${n.read ? '' : 'list-group-item-success'}">
            <div>
              <div class="${n.read ? '' : 'fw-semibold'}">
                <c:if test="${not n.read}">
                  <span class="badge text-bg-warning me-1">Mới</span>
                </c:if>
                <c:out value="${n.content}" />
              </div>
              <div class="small text-muted mt-1">
                <fmt:formatDate value="${n.createdAt}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
              </div>
            </div>
            <div class="d-flex gap-2">
              <c:if test="${not empty n.link}">
                <form method="post" action="${ctx}/account/notifications/read" class="d-inline">
                  <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                  <input type="hidden" name="id" value="${n.id}">
                  <input type="hidden" name="go" value="1">
                  <button class="btn btn-sm btn-success" type="submit">Xem</button>
                </form>
              </c:if>
              <c:if test="${not n.read}">
                <form method="post" action="${ctx}/account/notifications/read" class="d-inline">
                  <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                  <input type="hidden" name="id" value="${n.id}">
                  <button class="btn btn-sm btn-outline-secondary" type="submit">Đã đọc</button>
                </form>
              </c:if>
            </div>
          </div>
        </c:forEach>
      </div>
    </c:otherwise>
  </c:choose>
</t:layout>
