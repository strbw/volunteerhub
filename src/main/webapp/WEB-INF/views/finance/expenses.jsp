<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="route" value="${sessionScope.currentUser.role == 'ADMIN' ? '/admin/expenses' : '/org/expenses'}" />
<t:layout title="Quản lý khoản chi">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3"><h1 class="h3 mb-0">Quản lý khoản chi</h1><a class="btn btn-outline-primary" href="${ctx}/${sessionScope.currentUser.role == 'ADMIN' ? 'admin' : 'org'}/donations">Quản lý quyên góp</a></div>
  <c:if test="${not empty error}"><div class="alert alert-danger" role="alert"><c:out value="${error}" /></div></c:if>
  <section class="card mb-4" id="expenseForm"><div class="card-body">
    <h2 class="h5">${empty expense ? 'Thêm khoản chi' : 'Chỉnh sửa khoản chi'}</h2>
    <c:choose><c:when test="${empty campaigns}"><p>Bạn chưa có chiến dịch để ghi khoản chi.</p></c:when><c:otherwise>
    <form method="post" action="${ctx}${route}" enctype="multipart/form-data" class="row g-3">
      <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="action" value="save"><input type="hidden" name="id" value="${expense.id}">
      <div class="col-md-6"><label class="form-label" for="expenseCampaign">Chiến dịch</label>
        <c:choose><c:when test="${not empty expense}">
          <input type="hidden" name="campaignId" value="${expense.campaignId}">
          <select class="form-select" id="expenseCampaign" disabled><c:forEach items="${campaigns}" var="c"><c:if test="${c.id == expense.campaignId}"><option><c:out value="${c.title}" /></option></c:if></c:forEach></select>
        </c:when><c:otherwise>
          <select class="form-select" name="campaignId" id="expenseCampaign" required><option value="">Chọn chiến dịch</option><c:forEach items="${campaigns}" var="c"><option value="${c.id}" ${selectedCampaignId == c.id ? 'selected' : ''}>#${c.id} — <c:out value="${c.title}" /></option></c:forEach></select>
        </c:otherwise></c:choose>
      </div>
      <div class="col-md-6"><label class="form-label" for="expenseTitle">Nội dung chi</label><input class="form-control" id="expenseTitle" name="title" maxlength="200" value="<c:out value='${formError ? param.title : expense.title}'/>" required></div>
      <div class="col-md-4"><label class="form-label" for="expenseAmount">Số tiền (đồng)</label><input class="form-control" id="expenseAmount" name="amount" type="number" min="1" max="999999999999999" step="1" value="<c:out value='${formError ? param.amount : expense.amount}'/>" required></div>
      <div class="col-md-4"><label class="form-label" for="spentDate">Ngày chi</label><input class="form-control" id="spentDate" name="spentDate" type="date" min="1000-01-01" max="${today}" value="<c:out value='${formError ? param.spentDate : (empty expense ? today : expense.spentDate)}'/>" required></div>
      <div class="col-md-4"><label class="form-label" for="expenseProof">Ảnh chứng từ</label><input class="form-control" id="expenseProof" name="proof" type="file" accept="image/jpeg,image/png" ${empty expense ? 'required' : ''}><div class="form-text">JPG/PNG, tối đa 5 MB. ${empty expense ? 'Bắt buộc chọn ảnh.' : 'Để trống để giữ ảnh hiện tại.'} Sau lỗi cần chọn lại ảnh mới.</div>
        <c:if test="${not empty expense}"><a href="${ctx}/account/finance/proof?type=expense&amp;id=${expense.id}" target="_blank" rel="noopener">Xem chứng từ hiện tại</a></c:if>
      </div>
      <div class="col-12"><button class="btn btn-primary" type="submit">${empty expense ? 'Thêm khoản chi' : 'Lưu thay đổi'}</button><c:if test="${not empty expense}"> <a class="btn btn-outline-secondary" href="${ctx}${route}">Hủy chỉnh sửa</a></c:if></div>
    </form>
    </c:otherwise></c:choose>
  </div></section>
  <form method="get" action="${ctx}${route}" class="row g-2 align-items-end mb-3"><div class="col-md-8"><label class="form-label" for="expenseFilter">Lọc theo chiến dịch</label><select class="form-select" id="expenseFilter" name="campaignId"><option value="">Tất cả chiến dịch được quản lý</option><c:forEach items="${campaigns}" var="c"><option value="${c.id}" ${campaignId == c.id ? 'selected' : ''}>#${c.id} — <c:out value="${c.title}" /></option></c:forEach></select></div><div class="col-md-4"><button class="btn btn-outline-primary" type="submit">Lọc khoản chi</button></div></form>
  <c:choose><c:when test="${empty expenses}"><div class="alert alert-light border">Chưa có khoản chi phù hợp.</div></c:when><c:otherwise>
    <div class="table-responsive"><table class="table table-hover align-middle"><thead><tr><th>Mã / Chiến dịch</th><th>Nội dung chi</th><th>Số tiền</th><th>Ngày chi</th><th>Chứng từ</th><th>Thao tác</th></tr></thead><tbody>
    <c:forEach items="${expenses}" var="e"><tr><td>#${e.id}<div class="small text-muted"><c:out value="${e.campaignTitle}" /></div></td><td class="text-break"><c:out value="${e.title}" /></td><td class="text-nowrap"><fmt:formatNumber value="${e.amount}" pattern="#,##0" /> đ</td><td class="text-nowrap"><c:out value="${e.spentDate}" /></td><td><a href="${ctx}/account/finance/proof?type=expense&amp;id=${e.id}" target="_blank" rel="noopener">Xem ảnh</a></td><td><div class="d-flex gap-2"><a class="btn btn-outline-primary btn-sm" href="${ctx}${route}?edit=${e.id}#expenseForm">Sửa</a>
      <form method="post" action="${ctx}${route}" data-finance-confirm="Xóa khoản chi này và ảnh chứng từ kèm theo? Thao tác không thể hoàn tác."><input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${e.id}"><button class="btn btn-outline-danger btn-sm" type="submit">Xóa</button></form>
    </div></td></tr></c:forEach>
    </tbody></table></div>
  </c:otherwise></c:choose>
  <script src="${ctx}/assets/js/finance.js"></script>
</t:layout>
