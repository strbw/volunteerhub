<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Quản lý người dùng">
  <h3 class="mb-3">Quản lý người dùng</h3>
  <div class="table-responsive">
    <table class="table table-striped align-middle">
      <thead><tr><th>ID</th><th>Email</th><th>Họ tên</th><th>Vai trò</th><th>Trạng thái</th><th>Ngày tạo</th><th></th></tr></thead>
      <tbody>
      <c:forEach var="u" items="${users}">
        <tr>
          <td><c:out value="${u.id}" /></td>
          <td><c:out value="${u.email}" /></td>
          <td><c:out value="${u.fullName}" /></td>
          <td><c:out value="${u.role}" /></td>
          <td>
            <span class="badge ${u.status == 'ACTIVE' ? 'text-bg-success' : (u.status == 'PENDING' ? 'text-bg-warning' : 'text-bg-danger')}">
              <c:out value="${u.status}" />
            </span>
          </td>
          <td><fmt:formatDate value="${u.createdAt}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></td>
          <td>
            <c:if test="${u.role != 'ADMIN'}">
              <form method="post" action="${pageContext.request.contextPath}/admin/users" class="d-inline">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${u.id}">
                <c:if test="${u.status == 'PENDING'}"><button name="action" value="approve" class="btn btn-sm btn-success">Duyệt</button></c:if>
                <c:if test="${u.status == 'ACTIVE'}"><button name="action" value="lock" class="btn btn-sm btn-outline-danger">Khóa</button></c:if>
                <c:if test="${u.status == 'LOCKED'}"><button name="action" value="unlock" class="btn btn-sm btn-outline-success">Mở khóa</button></c:if>
              </form>
            </c:if>
          </td>
        </tr>
      </c:forEach>
      </tbody>
    </table>
  </div>
</t:layout>
