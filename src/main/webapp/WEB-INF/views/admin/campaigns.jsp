<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Duyệt chiến dịch">
  <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
    <h3 class="mb-0">Quản lý &amp; Duyệt chiến dịch</h3>
    <div class="btn-group btn-group-sm" role="group">
      <a class="btn ${empty statusFilter ? 'btn-success' : 'btn-outline-success'}" href="${ctx}/admin/campaigns">Tất cả</a>
      <a class="btn ${statusFilter == 'PENDING' ? 'btn-warning' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=PENDING">Chờ duyệt</a>
      <a class="btn ${statusFilter == 'APPROVED' ? 'btn-success' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=APPROVED">Đã duyệt</a>
      <a class="btn ${statusFilter == 'ONGOING' ? 'btn-primary' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=ONGOING">Đang diễn ra</a>
      <a class="btn ${statusFilter == 'COMPLETED' ? 'btn-secondary' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=COMPLETED">Hoàn thành</a>
      <a class="btn ${statusFilter == 'REJECTED' ? 'btn-danger' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=REJECTED">Bị từ chối</a>
      <a class="btn ${statusFilter == 'DRAFT' ? 'btn-dark' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=DRAFT">Nháp</a>
      <a class="btn ${statusFilter == 'CANCELLED' ? 'btn-dark' : 'btn-outline-secondary'}" href="${ctx}/admin/campaigns?status=CANCELLED">Đã hủy</a>
    </div>
  </div>

  <c:choose>
    <c:when test="${empty campaigns}">
      <div class="alert alert-info">Không có chiến dịch nào phù hợp với bộ lọc hiện tại.</div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-striped align-middle">
          <thead>
            <tr>
              <th>ID</th>
              <th>Chiến dịch &amp; Tổ chức</th>
              <th>Danh mục</th>
              <th>Thời gian</th>
              <th>Mục tiêu / TNV</th>
              <th>Trạng thái</th>
              <th style="min-width: 280px;">Xử lý</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="c" items="${campaigns}">
              <tr>
                <td><c:out value="${c.id}" /></td>
                <td>
                  <div class="fw-semibold"><c:out value="${c.title}" /></div>
                  <div class="small text-muted">Tổ chức: <c:out value="${c.orgName}" /> &middot; <c:out value="${c.location}" /></div>
                  <c:if test="${not empty c.rejectReason}">
                    <div class="small text-danger mt-1">Lý do từ chối: <c:out value="${c.rejectReason}" /></div>
                  </c:if>
                </td>
                <td><c:out value="${c.categoryName}" /></td>
                <td class="small">
                  <div><fmt:formatDate value="${c.startDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></div>
                  <div>&rarr; <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></div>
                </td>
                <td class="small">
                  <div><strong><fmt:formatNumber value="${c.goalAmount}" type="number" groupingUsed="true" /> đ</strong></div>
                  <div><c:out value="${c.quota}" /> TNV</div>
                </td>
                <td>
                  <c:choose>
                    <c:when test="${c.status == 'PENDING'}"><span class="badge text-bg-warning">Chờ duyệt</span></c:when>
                    <c:when test="${c.status == 'APPROVED'}"><span class="badge text-bg-success">Đã duyệt</span></c:when>
                    <c:when test="${c.status == 'ONGOING'}"><span class="badge text-bg-primary">Đang diễn ra</span></c:when>
                    <c:when test="${c.status == 'COMPLETED'}"><span class="badge text-bg-secondary">Hoàn thành</span></c:when>
                    <c:when test="${c.status == 'REJECTED'}"><span class="badge text-bg-danger">Bị từ chối</span></c:when>
                    <c:when test="${c.status == 'CANCELLED'}"><span class="badge text-bg-dark">Đã hủy</span></c:when>
                    <c:when test="${c.status == 'DRAFT'}"><span class="badge text-bg-light border text-dark">Nháp</span></c:when>
                    <c:otherwise><span class="badge text-bg-light border text-dark"><c:out value="${c.status}" /></span></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <c:choose>
                    <c:when test="${c.status == 'PENDING'}">
                      <form method="post" action="${ctx}/admin/campaigns/approve" class="mb-2">
                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                        <input type="hidden" name="id" value="<c:out value='${c.id}'/>">
                        <button type="submit" class="btn btn-sm btn-success">Duyệt chiến dịch</button>
                      </form>
                      <form method="post" action="${ctx}/admin/campaigns/reject" class="d-flex gap-1" novalidate>
                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                        <input type="hidden" name="id" value="<c:out value='${c.id}'/>">
                        <input type="text" name="reason" class="form-control form-control-sm" maxlength="500"
                               placeholder="Nhập lý do từ chối (bắt buộc)...">
                        <button type="submit" class="btn btn-sm btn-outline-danger text-nowrap">Từ chối</button>
                      </form>
                    </c:when>
                    <c:when test="${c.status == 'APPROVED' or c.status == 'ONGOING' or c.status == 'COMPLETED'}">
                      <a class="btn btn-sm btn-outline-secondary" href="${ctx}/campaigns/detail?id=${c.id}">Xem trang công khai</a>
                    </c:when>
                    <c:otherwise>
                      <span class="text-muted small">Không có thao tác</span>
                    </c:otherwise>
                  </c:choose>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</t:layout>
