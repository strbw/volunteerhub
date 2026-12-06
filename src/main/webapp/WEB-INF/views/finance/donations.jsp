<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="route" value="${manage ? (sessionScope.currentUser.role == 'ADMIN' ? '/admin/donations' : '/org/donations') : '/account/donations'}" />
<t:layout title="Quyên góp">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">${manage ? 'Quản lý quyên góp' : 'Quyên góp của tôi'}</h1>
    <c:if test="${manage}"><a class="btn btn-outline-primary" href="${ctx}/${sessionScope.currentUser.role == 'ADMIN' ? 'admin' : 'org'}/expenses">Quản lý khoản chi</a></c:if>
  </div>
  <c:if test="${not empty error}"><div class="alert alert-danger" role="alert"><c:out value="${error}" /></div></c:if>
  <c:choose>
    <c:when test="${not manage}">
      <section class="card mb-4"><div class="card-body">
        <h2 class="h5">Gửi thông tin quyên góp</h2>
        <p class="text-muted">Ghi nhận số tiền bạn đã chuyển cho chiến dịch để tổ chức kiểm tra. Biểu mẫu này không tự thực hiện thanh toán.</p>
        <c:choose><c:when test="${empty campaigns}"><p class="mb-0">Chưa có chiến dịch đang nhận quyên góp.</p></c:when><c:otherwise>
        <form method="post" action="${ctx}${route}?_csrf=<c:out value='${sessionScope.csrfToken}'/>" enctype="multipart/form-data" class="row g-3">
          <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
          <input type="hidden" name="action" value="donate">
          <div class="col-md-8"><label class="form-label" for="donationCampaign">Chiến dịch</label>
            <select class="form-select" name="campaignId" id="donationCampaign" required><option value="">Chọn chiến dịch</option>
              <c:forEach items="${campaigns}" var="c"><option value="${c.id}" ${selectedCampaignId == c.id ? 'selected' : ''}>#${c.id} — <c:out value="${c.title}" /></option></c:forEach>
            </select>
          </div>
          <div class="col-md-4"><label class="form-label" for="donationAmount">Số tiền (đồng)</label><input class="form-control" type="number" min="1" max="999999999999999" step="1" name="amount" id="donationAmount" value="<c:out value='${param.amount}'/>" required></div>
          <div class="col-md-8"><label class="form-label" for="donationMessage">Lời nhắn</label><textarea class="form-control" name="message" id="donationMessage" maxlength="500" rows="2"><c:out value="${param.message}" /></textarea></div>
          <div class="col-md-4"><label class="form-label" for="donationProof">Ảnh chuyển khoản (không bắt buộc)</label><input class="form-control" type="file" name="proof" id="donationProof" accept="image/jpeg,image/png"><div class="form-text">JPG/PNG, tối đa 2 MB. Khi gửi lại sau lỗi, cần chọn lại ảnh.</div></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" name="anonymous" id="anonymous" ${param.anonymous == 'on' ? 'checked' : ''}><label class="form-check-label" for="anonymous">Ẩn tên trên danh sách công khai</label></div><p class="form-text mb-0">Tổ chức và quản trị viên vẫn xem được tên để đối soát.</p></div>
          <div class="col-12"><button class="btn btn-primary" type="submit">Gửi quyên góp</button></div>
        </form>
        </c:otherwise></c:choose>
      </div></section>
    </c:when>
    <c:otherwise>
      <p class="text-muted">Chỉ xác nhận sau khi đã đối chiếu số tiền thực nhận. Mỗi quyên góp chỉ được xử lý một lần.</p>
      <form method="get" action="${ctx}${route}" class="row g-2 align-items-end mb-4">
        <div class="col-md-6"><label class="form-label" for="filterCampaign">Chiến dịch</label><select class="form-select" name="campaignId" id="filterCampaign"><option value="">Tất cả chiến dịch được quản lý</option><c:forEach items="${campaigns}" var="c"><option value="${c.id}" ${campaignId == c.id ? 'selected' : ''}>#${c.id} — <c:out value="${c.title}" /></option></c:forEach></select></div>
        <div class="col-md-3"><label class="form-label" for="filterStatus">Trạng thái</label><select class="form-select" name="status" id="filterStatus"><option value="">Tất cả</option><option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>Chờ xác nhận</option><option value="CONFIRMED" ${status == 'CONFIRMED' ? 'selected' : ''}>Đã xác nhận</option><option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>Đã từ chối</option></select></div>
        <div class="col-md-3"><button class="btn btn-primary" type="submit">Lọc danh sách</button></div>
      </form>
      <c:if test="${not empty donationSummary}">
        <div class="alert alert-success d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
          <div>
            <strong>Tổng thu đã xác nhận:</strong>
            <fmt:formatNumber value="${donationSummary.totalConfirmed}" pattern="#,##0" /> đ
            <c:if test="${donationSummary.goalAmount > 0}">
              / <fmt:formatNumber value="${donationSummary.goalAmount}" pattern="#,##0" /> đ
              (<strong><c:out value="${donationSummary.progressPercent}" />%</strong>)
            </c:if>
          </div>
          <span class="small"><c:out value="${donationSummary.confirmedCount}" /> khoản CONFIRMED</span>
        </div>
      </c:if>
    </c:otherwise>
  </c:choose>
  <h2 class="h5">${manage ? 'Danh sách quyên góp' : 'Lịch sử quyên góp'}</h2>
  <c:choose><c:when test="${empty donations}"><div class="alert alert-light border">Chưa có quyên góp phù hợp.</div></c:when><c:otherwise>
    <div class="table-responsive"><table class="table table-hover align-middle"><thead><tr><th>Mã / Chiến dịch</th><th>Người quyên góp</th><th>Số tiền</th><th>Lời nhắn</th><th>Thời gian</th><th>Chứng từ</th><th>Trạng thái</th><c:if test="${manage}"><th>Thao tác</th></c:if></tr></thead><tbody>
      <c:forEach items="${donations}" var="d"><tr>
        <td>#${d.id}<div class="small text-muted"><c:out value="${d.campaignTitle}" /></div></td>
        <td><c:out value="${d.donorName}" /><c:if test="${d.anonymous}"><div class="small text-muted">Ẩn tên công khai</div></c:if></td>
        <td class="text-nowrap"><fmt:formatNumber value="${d.amount}" pattern="#,##0" /> đ</td><td class="text-break"><c:out value="${d.message}" /></td>
        <td class="text-nowrap small">
          <c:if test="${d.createdAtDate != null}"><fmt:formatDate value="${d.createdAtDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></c:if>
          <c:if test="${d.confirmedAtDate != null}"><div class="text-success">XN: <fmt:formatDate value="${d.confirmedAtDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" /></div></c:if>
        </td>
        <td><c:choose><c:when test="${not empty d.proofImage}"><a href="${ctx}/account/finance/proof?type=donation&amp;id=${d.id}" target="_blank" rel="noopener">Xem ảnh</a></c:when><c:otherwise>Không có</c:otherwise></c:choose></td>
        <td><c:choose><c:when test="${d.status == 'CONFIRMED'}"><span class="badge text-bg-success">Đã xác nhận</span></c:when><c:when test="${d.status == 'REJECTED'}"><span class="badge text-bg-danger">Đã từ chối</span></c:when><c:otherwise><span class="badge text-bg-warning">Chờ xác nhận</span></c:otherwise></c:choose></td>
        <c:if test="${manage}"><td><c:if test="${d.status == 'PENDING'}">
          <div class="d-flex gap-1">
            <form method="post" action="${ctx}${route}/confirm" data-finance-confirm="Bạn đã đối chiếu quyên góp này và muốn xác nhận?">
              <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${d.id}"><c:if test="${campaignId > 0}"><input type="hidden" name="campaignId" value="${campaignId}"></c:if>
              <button class="btn btn-success btn-sm" type="submit">Xác nhận</button>
            </form>
            <form method="post" action="${ctx}${route}/reject" data-finance-confirm="Bạn chắc chắn muốn từ chối khoản quyên góp này?">
              <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${d.id}"><c:if test="${campaignId > 0}"><input type="hidden" name="campaignId" value="${campaignId}"></c:if>
              <button class="btn btn-outline-danger btn-sm" type="submit">Từ chối</button>
            </form>
          </div>
        </c:if></td></c:if>
      </tr></c:forEach>
    </tbody></table></div>
  </c:otherwise></c:choose>
  <script src="${ctx}/assets/js/finance.js"></script>
</t:layout>
