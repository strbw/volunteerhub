<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Danh sách chiến dịch">
  <h3 class="mb-3">Chiến dịch thiện nguyện</h3>

  <form method="get" action="${ctx}/campaigns" class="card card-body bg-light mb-4">
    <div class="row g-2 align-items-end">
      <div class="col-md-4">
        <label class="form-label small mb-1" for="q">Từ khóa</label>
        <input type="text" id="q" name="q" class="form-control" value="<c:out value='${q}'/>"
               placeholder="Tìm theo tên hoặc mô tả...">
      </div>
      <div class="col-md-2">
        <label class="form-label small mb-1" for="categoryId">Danh mục</label>
        <select id="categoryId" name="categoryId" class="form-select">
          <option value="">Tất cả danh mục</option>
          <c:forEach var="cat" items="${categories}">
            <option value="<c:out value='${cat.id}'/>"
                    <c:if test="${categoryId == cat.id}">selected</c:if>>
              <c:out value="${cat.name}" />
            </option>
          </c:forEach>
        </select>
      </div>
      <div class="col-md-2">
        <label class="form-label small mb-1" for="location">Địa điểm</label>
        <input type="text" id="location" name="location" class="form-control" value="<c:out value='${location}'/>"
               placeholder="Ví dụ: Quy Nhơn">
      </div>
      <div class="col-md-2">
        <label class="form-label small mb-1" for="status">Trạng thái</label>
        <select id="status" name="status" class="form-select">
          <option value="">Tất cả công khai</option>
          <option value="APPROVED" <c:if test="${status == 'APPROVED'}">selected</c:if>>Sắp diễn ra (APPROVED)</option>
          <option value="ONGOING" <c:if test="${status == 'ONGOING'}">selected</c:if>>Đang diễn ra (ONGOING)</option>
          <option value="COMPLETED" <c:if test="${status == 'COMPLETED'}">selected</c:if>>Đã hoàn thành (COMPLETED)</option>
        </select>
      </div>
      <div class="col-md-2 d-flex gap-1">
        <button type="submit" class="btn btn-success flex-grow-1">Tìm kiếm</button>
        <a class="btn btn-outline-secondary" href="${ctx}/campaigns" title="Xóa bộ lọc">Đặt lại</a>
      </div>
    </div>
  </form>

  <p class="text-muted small mb-3">
    Tìm thấy <strong><c:out value="${result.totalItems}" /></strong> chiến dịch
    <c:if test="${result.totalItems > 0}">
      (trang <c:out value="${result.page}" /> / <c:out value="${result.totalPages}" />)
    </c:if>
  </p>

  <c:choose>
    <c:when test="${empty result.items}">
      <div class="alert alert-info">Không tìm thấy chiến dịch nào phù hợp.</div>
    </c:when>
    <c:otherwise>
      <div class="row g-3">
        <c:forEach var="c" items="${result.items}">
          <div class="col-md-6 col-lg-4">
            <div class="card h-100 shadow-sm">
              <div class="card-body d-flex flex-column">
                <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                  <span class="badge text-bg-primary"><c:out value="${c.categoryName}" /></span>
                  <c:choose>
                    <c:when test="${c.status == 'APPROVED'}"><span class="badge text-bg-success">Sắp diễn ra</span></c:when>
                    <c:when test="${c.status == 'ONGOING'}"><span class="badge text-bg-info">Đang diễn ra</span></c:when>
                    <c:otherwise><span class="badge text-bg-secondary">Đã hoàn thành</span></c:otherwise>
                  </c:choose>
                </div>
                <h5 class="card-title">
                  <a class="text-decoration-none text-dark" href="${ctx}/campaigns/detail?id=${c.id}">
                    <c:out value="${c.title}" />
                  </a>
                </h5>
                <p class="card-text text-muted small mb-1">Tổ chức: <c:out value="${c.orgName}" /></p>
                <p class="card-text text-muted small mb-1">Địa điểm: <c:out value="${c.location}" /></p>
                <p class="card-text text-muted small mb-2">
                  Bắt đầu: <fmt:formatDate value="${c.startDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
                </p>
                <p class="card-text small mt-auto mb-3">
                  Mục tiêu: <strong><fmt:formatNumber value="${c.goalAmount}" type="number" groupingUsed="true" /> đ</strong>
                  &middot; Cần <strong><c:out value="${c.quota}" /></strong> TNV
                </p>
                <div class="d-flex gap-2">
                  <a class="btn btn-outline-success btn-sm flex-grow-1" href="${ctx}/campaigns/detail?id=${c.id}">Xem chi tiết</a>
                  <a class="btn btn-outline-secondary btn-sm" href="${ctx}/campaigns/finance?id=${c.id}">Tài chính</a>
                </div>
              </div>
            </div>
          </div>
        </c:forEach>
      </div>

      <c:if test="${result.totalPages > 1}">
        <nav aria-label="Phân trang chiến dịch" class="mt-4">
          <ul class="pagination justify-content-center">
            <c:url var="prevUrl" value="/campaigns">
              <c:if test="${not empty q}"><c:param name="q" value="${q}" /></c:if>
              <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}" /></c:if>
              <c:if test="${not empty location}"><c:param name="location" value="${location}" /></c:if>
              <c:if test="${not empty status}"><c:param name="status" value="${status}" /></c:if>
              <c:param name="page" value="${result.page - 1}" />
            </c:url>
            <li class="page-item ${result.hasPrevious ? '' : 'disabled'}">
              <a class="page-link" href="${result.hasPrevious ? prevUrl : '#'}">Trang trước</a>
            </li>

            <c:forEach var="p" begin="1" end="${result.totalPages}">
              <c:url var="pUrl" value="/campaigns">
                <c:if test="${not empty q}"><c:param name="q" value="${q}" /></c:if>
                <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}" /></c:if>
                <c:if test="${not empty location}"><c:param name="location" value="${location}" /></c:if>
                <c:if test="${not empty status}"><c:param name="status" value="${status}" /></c:if>
                <c:param name="page" value="${p}" />
              </c:url>
              <li class="page-item ${p == result.page ? 'active' : ''}">
                <a class="page-link" href="${pUrl}"><c:out value="${p}" /></a>
              </li>
            </c:forEach>

            <c:url var="nextUrl" value="/campaigns">
              <c:if test="${not empty q}"><c:param name="q" value="${q}" /></c:if>
              <c:if test="${not empty categoryId}"><c:param name="categoryId" value="${categoryId}" /></c:if>
              <c:if test="${not empty location}"><c:param name="location" value="${location}" /></c:if>
              <c:if test="${not empty status}"><c:param name="status" value="${status}" /></c:if>
              <c:param name="page" value="${result.page + 1}" />
            </c:url>
            <li class="page-item ${result.hasNext ? '' : 'disabled'}">
              <a class="page-link" href="${result.hasNext ? nextUrl : '#'}">Trang sau</a>
            </li>
          </ul>
        </nav>
      </c:if>
    </c:otherwise>
  </c:choose>
</t:layout>
