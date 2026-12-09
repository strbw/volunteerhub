<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Hoạt động của tôi">
  <h3 class="mb-3">Hoạt động của tôi</h3>
  <c:if test="${empty rows}">
    <div class="alert alert-info">Bạn chưa đăng ký chiến dịch nào. <a href="${ctx}/campaigns">Xem các chiến dịch</a></div>
  </c:if>
  <c:if test="${not empty rows}">
  <div class="table-responsive">
    <table class="table table-striped align-middle">
      <thead><tr><th>Chiến dịch</th><th>Trạng thái chiến dịch</th><th>Đăng ký</th><th>Điểm danh</th><th>Ngày đăng ký</th><th></th></tr></thead>
      <tbody>
      <c:forEach var="r" items="${rows}">
        <tr>
          <td><a href="${ctx}/campaigns/detail?id=${r.campaignId}"><c:out value="${r.campaignTitle}" /></a></td>
          <td><c:out value="${campVn[r.campaignStatus]}" /></td>
          <td><span class="badge ${r.status == 'APPROVED' ? 'text-bg-success' : (r.status == 'PENDING' ? 'text-bg-warning' : 'text-bg-secondary')}"><c:out value="${regVn[r.status]}" /></span></td>
          <td><c:out value="${r.attended ? 'Có mặt' : '-'}" /></td>
          <td><fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></td>
          <td>
            <c:if test="${r.cancellable}">
              <form method="post" action="${ctx}/volunteer/cancel" onsubmit="return confirm('Hủy đăng ký này?');">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="id" value="${r.id}">
                <button class="btn btn-sm btn-outline-danger">Hủy đăng ký</button>
              </form>
            </c:if>
          </td>
        </tr>
      </c:forEach>
      </tbody>
    </table>
  </div>
  </c:if>
</t:layout>
