<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Tuyển tình nguyện viên">
  <h3 class="mb-3">Tuyển tình nguyện viên và tiến trình chiến dịch</h3>
  <c:if test="${not empty error}"><div class="alert alert-danger"><c:out value="${error}" /></div></c:if>

  <div class="table-responsive mb-4">
    <table class="table table-striped align-middle">
      <thead><tr><th>Chiến dịch</th><th>Trạng thái</th><th>Đã duyệt / Cần</th><th>Chờ duyệt</th><th></th></tr></thead>
      <tbody>
      <c:forEach var="o" items="${campaigns}">
        <tr class="${selected.id == o.id ? 'table-active' : ''}">
          <td><c:out value="${o.title}" /></td>
          <td><c:out value="${campVn[o.status]}" /></td>
          <td>${o.approved} / ${o.quota}</td>
          <td>${o.pending}</td>
          <td class="text-nowrap">
            <a class="btn btn-sm btn-outline-primary" href="${ctx}/org/registrations?campaignId=${o.id}">Xem đăng ký</a>
            <c:if test="${o.startable}">
              <form class="d-inline" method="post" action="${ctx}/org/campaigns/start" onsubmit="return confirm('Bắt đầu chiến dịch này?');">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="campaignId" value="${o.id}">
                <button class="btn btn-sm btn-success">Bắt đầu</button>
              </form>
            </c:if>
            <c:if test="${o.completable}">
              <form class="d-inline" method="post" action="${ctx}/org/campaigns/complete" onsubmit="return confirm('Hoàn thành chiến dịch? Sau đó thu chi sẽ bị khóa.');">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                <input type="hidden" name="campaignId" value="${o.id}">
                <button class="btn btn-sm btn-warning">Hoàn thành</button>
              </form>
            </c:if>
          </td>
        </tr>
      </c:forEach>
      <c:if test="${empty campaigns}"><tr><td colspan="5" class="text-center text-muted">Chưa có chiến dịch nào.</td></tr></c:if>
      </tbody>
    </table>
  </div>

  <c:if test="${not empty selected}">
    <h5>Đăng ký của: <c:out value="${selected.title}" /></h5>
    <c:if test="${selected.status == 'ONGOING'}"><p class="text-success small">Chiến dịch đang diễn ra: có thể điểm danh.</p></c:if>
    <div class="table-responsive">
      <table class="table table-sm table-striped align-middle">
        <thead><tr><th>Họ tên</th><th>Email</th><th>Điện thoại</th><th>Đăng ký</th><th>Trạng thái</th><th>Điểm danh</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="r" items="${rows}">
          <tr>
            <td><c:out value="${r.fullName}" /></td>
            <td><c:out value="${r.email}" /></td>
            <td><c:out value="${r.phone}" /></td>
            <td><fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></td>
            <td><span class="badge ${r.status == 'APPROVED' ? 'text-bg-success' : (r.status == 'PENDING' ? 'text-bg-warning' : 'text-bg-secondary')}"><c:out value="${regVn[r.status]}" /></span></td>
            <td><c:out value="${r.attended ? 'Có mặt' : '-'}" /></td>
            <td class="text-nowrap">
              <c:if test="${r.status == 'PENDING'}">
                <form class="d-inline" method="post" action="${ctx}/org/registrations/approve">
                  <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                  <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="campaignId" value="${selected.id}">
                  <button class="btn btn-sm btn-success">Duyệt</button>
                </form>
                <form class="d-inline" method="post" action="${ctx}/org/registrations/reject">
                  <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                  <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="campaignId" value="${selected.id}">
                  <button class="btn btn-sm btn-outline-danger">Từ chối</button>
                </form>
              </c:if>
              <c:if test="${r.attendanceOpen}">
                <form class="d-inline" method="post" action="${ctx}/org/attendance">
                  <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                  <input type="hidden" name="id" value="${r.id}"><input type="hidden" name="campaignId" value="${selected.id}">
                  <input type="hidden" name="attended" value="${r.attended ? '0' : '1'}">
                  <button class="btn btn-sm btn-outline-primary">${r.attended ? 'Bỏ điểm danh' : 'Điểm danh'}</button>
                </form>
              </c:if>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty rows}"><tr><td colspan="7" class="text-center text-muted">Chưa có ai đăng ký.</td></tr></c:if>
        </tbody>
      </table>
    </div>
    <a class="btn btn-outline-success btn-sm" href="${ctx}/org/reports/export?type=registrations&campaignId=${selected.id}">Tải CSV danh sách</a>
  </c:if>
</t:layout>
