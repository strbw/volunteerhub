<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Chiến dịch của tổ chức">
  <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
    <h3 class="mb-0">Chiến dịch của tôi</h3>
    <a class="btn btn-success" href="${ctx}/org/campaigns/create">+ Tạo chiến dịch mới</a>
  </div>

  <c:if test="${not empty error}">
    <div class="alert alert-danger"><c:out value="${error}" /></div>
  </c:if>

  <c:choose>
    <c:when test="${empty campaigns}">
      <div class="alert alert-info">Tổ chức của bạn chưa có chiến dịch nào. Hãy bấm <strong>Tạo chiến dịch mới</strong> để bắt đầu.</div>
    </c:when>
    <c:otherwise>
      <div class="table-responsive">
        <table class="table table-striped table-hover align-middle">
          <thead>
            <tr>
              <th>ID</th>
              <th>Tên chiến dịch</th>
              <th>Danh mục</th>
              <th>Thời gian</th>
              <th>TNV / Mục tiêu</th>
              <th>Trạng thái</th>
              <th style="min-width: 220px;">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="c" items="${campaigns}">
              <tr>
                <td><c:out value="${c.id}" /></td>
                <td>
                  <div class="fw-semibold"><c:out value="${c.title}" /></div>
                  <div class="small text-muted"><c:out value="${c.location}" /></div>
                  <c:if test="${c.status == 'REJECTED' and not empty c.rejectReason}">
                    <div class="small text-danger mt-1">
                      Lý do từ chối: <c:out value="${c.rejectReason}" />
                    </div>
                  </c:if>
                </td>
                <td><c:out value="${c.categoryName}" /></td>
                <td class="small">
                  <div>Bắt đầu: <fmt:formatDate value="${c.startDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></div>
                  <div>Kết thúc: <fmt:formatDate value="${c.endDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></div>
                </td>
                <td class="small">
                  <div>Cần: <strong><c:out value="${c.quota}" /></strong> TNV</div>
                  <div>Mục tiêu: <strong><fmt:formatNumber value="${c.goalAmount}" type="number" groupingUsed="true" /> đ</strong></div>
                </td>
                <td>
                  <c:choose>
                    <c:when test="${c.status == 'APPROVED'}"><span class="badge text-bg-success">Đã duyệt</span></c:when>
                    <c:when test="${c.status == 'ONGOING'}"><span class="badge text-bg-primary">Đang diễn ra</span></c:when>
                    <c:when test="${c.status == 'COMPLETED'}"><span class="badge text-bg-secondary">Hoàn thành</span></c:when>
                    <c:when test="${c.status == 'PENDING'}"><span class="badge text-bg-warning">Chờ duyệt</span></c:when>
                    <c:when test="${c.status == 'REJECTED'}"><span class="badge text-bg-danger">Bị từ chối</span></c:when>
                    <c:when test="${c.status == 'CANCELLED'}"><span class="badge text-bg-dark">Đã hủy</span></c:when>
                    <c:when test="${c.status == 'DRAFT'}"><span class="badge text-bg-light border text-dark">Nháp</span></c:when>
                    <c:otherwise><span class="badge text-bg-light border text-dark"><c:out value="${c.status}" /></span></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <div class="d-flex flex-wrap gap-1">
                    <c:if test="${c.status == 'DRAFT' or c.status == 'REJECTED'}">
                      <a class="btn btn-sm btn-outline-primary" href="${ctx}/org/campaigns/edit?id=${c.id}">Sửa</a>
                      <form method="post" action="${ctx}/org/campaigns/submit" class="d-inline">
                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                        <input type="hidden" name="id" value="<c:out value='${c.id}'/>">
                        <button type="submit" class="btn btn-sm btn-success">Gửi duyệt</button>
                      </form>
                    </c:if>
                    <c:if test="${c.status == 'APPROVED' or c.status == 'ONGOING' or c.status == 'COMPLETED'}">
                      <a class="btn btn-sm btn-outline-secondary" href="${ctx}/campaigns/detail?id=${c.id}">Xem công khai</a>
                    </c:if>
                    <c:if test="${c.status != 'COMPLETED' and c.status != 'CANCELLED'}">
                      <form method="post" action="${ctx}/org/campaigns/cancel" class="d-inline"
                            onsubmit="return confirm('Bạn có chắc muốn hủy chiến dịch này?');">
                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                        <input type="hidden" name="id" value="<c:out value='${c.id}'/>">
                        <button type="submit" class="btn btn-sm btn-outline-danger">Hủy</button>
                      </form>
                    </c:if>
                  </div>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</t:layout>
