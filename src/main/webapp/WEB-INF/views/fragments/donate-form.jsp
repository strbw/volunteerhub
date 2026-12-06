<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%--
  Fragment quyên góp dùng chung (M3 - C làm sẵn cho B nhúng vào trang chi tiết chiến dịch):
    <jsp:include page="/WEB-INF/views/fragments/donate-form.jsp" />
  Yêu cầu request attribute:
    - campaign (Campaign hoặc FinanceCampaign: có id, title, status, goalAmount)
  Tùy chọn (do PublicDonateServlet hoặc CampaignPublicServlet cung cấp):
    - donationSummary (DonationSummary: totalConfirmed, goalAmount, progressPercent, confirmedCount)
    - publicDonors (List<Donation>: chỉ khoản CONFIRMED, đã ẩn tên với khoản isAnonymous)
    - donateReturnTo (đường dẫn nội bộ quay lại sau POST, mặc định /donate?campaignId=...)
--%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:if test="${not empty campaign}">
  <section class="card mb-4" id="donate-section">
    <div class="card-body">
      <div class="d-flex flex-wrap justify-content-between align-items-baseline gap-2 mb-2">
        <h2 class="h5 mb-0">Quyên góp cho chiến dịch</h2>
        <span class="badge text-bg-secondary"><c:out value="${campaign.status}" /></span>
      </div>

      <c:if test="${not empty donationSummary}">
        <div class="p-3 bg-light rounded border mb-3">
          <div class="d-flex flex-wrap justify-content-between align-items-baseline gap-2 mb-1">
            <div>
              <span class="fs-5 fw-bold text-success">
                <fmt:formatNumber value="${donationSummary.totalConfirmed}" pattern="#,##0" /> đ
              </span>
              <c:if test="${donationSummary.goalAmount > 0}">
                <span class="text-muted">
                  / mục tiêu <fmt:formatNumber value="${donationSummary.goalAmount}" pattern="#,##0" /> đ
                </span>
              </c:if>
            </div>
            <div class="small text-muted">
              <strong><c:out value="${donationSummary.progressPercent}" />%</strong>
              · <c:out value="${donationSummary.confirmedCount}" /> lượt đã xác nhận
            </div>
          </div>
          <c:if test="${donationSummary.goalAmount > 0}">
            <div class="progress" role="progressbar"
                 aria-valuenow="${donationSummary.progressBarPercent}" aria-valuemin="0" aria-valuemax="100"
                 style="height: 10px;">
              <div class="progress-bar bg-success" style="width: ${donationSummary.progressBarPercent}%"></div>
            </div>
          </c:if>
          <div class="form-text mt-1 mb-0">Tổng thu chỉ tính các khoản quyên góp đã được tổ chức xác nhận.</div>
        </div>
      </c:if>

      <c:choose>
        <c:when test="${campaign.status == 'APPROVED' || campaign.status == 'ONGOING'}">
          <form method="post"
                action="${ctx}/donate?_csrf=<c:out value='${sessionScope.csrfToken}'/>"
                enctype="multipart/form-data"
                class="row g-3">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <input type="hidden" name="campaignId" value="${campaign.id}">
            <c:if test="${not empty donateReturnTo}">
              <input type="hidden" name="returnTo" value="<c:out value='${donateReturnTo}'/>">
            </c:if>

            <div class="col-md-6">
              <label class="form-label" for="publicDonorName">Tên nhà hảo tâm</label>
              <c:choose>
                <c:when test="${not empty sessionScope.currentUser}">
                  <input class="form-control" id="publicDonorName" type="text"
                         value="<c:out value='${sessionScope.currentUser.fullName}'/>" disabled>
                  <div class="form-text">Lấy tự động từ tài khoản đang đăng nhập.</div>
                </c:when>
                <c:otherwise>
                  <input class="form-control" id="publicDonorName" name="donorName" type="text"
                         maxlength="100" required value="<c:out value='${param.donorName}'/>"
                         placeholder="Nhập họ tên của bạn">
                </c:otherwise>
              </c:choose>
            </div>

            <div class="col-md-6">
              <label class="form-label" for="publicDonateAmount">Số tiền (đồng)</label>
              <input class="form-control" id="publicDonateAmount" name="amount" type="number"
                     min="1" max="999999999999999" step="1" required
                     value="<c:out value='${param.amount}'/>" placeholder="Ví dụ: 100000">
            </div>

            <div class="col-md-8">
              <label class="form-label" for="publicDonateMessage">Lời nhắn (không bắt buộc)</label>
              <textarea class="form-control" id="publicDonateMessage" name="message"
                        maxlength="500" rows="2"><c:out value="${param.message}" /></textarea>
            </div>

            <div class="col-md-4">
              <label class="form-label" for="publicDonateProof">Ảnh biên lai (không bắt buộc)</label>
              <input class="form-control" id="publicDonateProof" name="proof" type="file"
                     accept="image/jpeg,image/png">
              <div class="form-text">JPG/PNG, tối đa 2 MB.</div>
            </div>

            <div class="col-12">
              <div class="form-check">
                <input class="form-check-input" type="checkbox" name="anonymous" id="publicDonateAnonymous"
                       ${param.anonymous == 'on' ? 'checked' : ''}>
                <label class="form-check-label" for="publicDonateAnonymous">
                  Ẩn danh (hiển thị là “Nhà hảo tâm ẩn danh” trên danh sách công khai)
                </label>
              </div>
            </div>

            <div class="col-12">
              <button class="btn btn-success" type="submit">Gửi quyên góp</button>
            </div>
          </form>
        </c:when>
        <c:otherwise>
          <div class="alert alert-light border mb-0">
            Chiến dịch này hiện không còn nhận quyên góp mới.
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </section>

  <c:if test="${publicDonors != null}">
    <section class="card mb-4" id="public-donors-section">
      <div class="card-body">
        <h3 class="h5 mb-3">Danh sách nhà hảo tâm đã xác nhận</h3>
        <c:choose>
          <c:when test="${empty publicDonors}">
            <p class="text-muted mb-0">Chưa có khoản quyên góp nào được xác nhận cho chiến dịch này.</p>
          </c:when>
          <c:otherwise>
            <div class="table-responsive">
              <table class="table table-hover align-middle mb-0">
                <thead>
                  <tr>
                    <th>Nhà hảo tâm</th>
                    <th>Số tiền</th>
                    <th>Lời nhắn</th>
                    <th>Thời gian xác nhận</th>
                  </tr>
                </thead>
                <tbody>
                  <c:forEach items="${publicDonors}" var="d">
                    <tr>
                      <td class="fw-medium"><c:out value="${d.donorName}" /></td>
                      <td class="text-nowrap text-success fw-semibold">
                        <fmt:formatNumber value="${d.amount}" pattern="#,##0" /> đ
                      </td>
                      <td class="text-break"><c:out value="${d.message}" /></td>
                      <td class="text-nowrap small text-muted">
                        <c:choose>
                          <c:when test="${d.confirmedAtDate != null}">
                            <fmt:formatDate value="${d.confirmedAtDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
                          </c:when>
                          <c:when test="${d.createdAtDate != null}">
                            <fmt:formatDate value="${d.createdAtDate}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh" />
                          </c:when>
                        </c:choose>
                      </td>
                    </tr>
                  </c:forEach>
                </tbody>
              </table>
            </div>
          </c:otherwise>
        </c:choose>
      </div>
    </section>
  </c:if>
</c:if>
