(() => {
  if (typeof Chart === 'undefined') return;

  const fmtVnd = value => new Intl.NumberFormat('vi-VN').format(Number(value || 0)) + ' đ';

  // 1. Biểu đồ thu - chi - số dư trên trang công khai tài chính
  const pubCanvas = document.getElementById('publicFinanceChart');
  if (pubCanvas) {
    new Chart(pubCanvas, {
      type: 'bar',
      data: {
        labels: ['Tổng thu đã xác nhận', 'Tổng chi', 'Số dư còn lại'],
        datasets: [{
          label: 'Số tiền (VNĐ)',
          data: [
            Number(pubCanvas.dataset.income || 0),
            Number(pubCanvas.dataset.expense || 0),
            Number(pubCanvas.dataset.balance || 0)
          ],
          backgroundColor: ['#216b4b', '#dc3545', '#0d6efd'],
          borderRadius: 4
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: false },
          tooltip: { callbacks: { label: ctx => fmtVnd(ctx.parsed.y) } }
        },
        scales: { y: { beginAtZero: true } }
      }
    });
  }

  // 2. Biểu đồ thu - chi theo tháng (Admin & Tổ chức)
  const monthlyCanvas = document.getElementById('monthlyFinanceChart');
  if (monthlyCanvas) {
    const labels = (monthlyCanvas.dataset.labels || '').split('|').filter(Boolean);
    const donations = (monthlyCanvas.dataset.donations || '').split('|').map(Number);
    const expenses = (monthlyCanvas.dataset.expenses || '').split('|').map(Number);
    new Chart(monthlyCanvas, {
      type: 'bar',
      data: {
        labels,
        datasets: [
          { label: 'Quyên góp xác nhận', data: donations, backgroundColor: '#216b4b', borderRadius: 3 },
          { label: 'Khoản chi', data: expenses, backgroundColor: '#dc3545', borderRadius: 3 }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { tooltip: { callbacks: { label: ctx => `${ctx.dataset.label}: ${fmtVnd(ctx.parsed.y)}` } } },
        scales: { y: { beginAtZero: true } }
      }
    });
  }

  // 3. Biểu đồ chiến dịch theo trạng thái (Admin)
  const statusCanvas = document.getElementById('campaignStatusChart');
  if (statusCanvas) {
    const labels = (statusCanvas.dataset.labels || '').split('|').filter(Boolean);
    const counts = (statusCanvas.dataset.counts || '').split('|').map(Number);
    new Chart(statusCanvas, {
      type: 'doughnut',
      data: {
        labels,
        datasets: [{
          data: counts,
          backgroundColor: ['#6c757d', '#ffc107', '#216b4b', '#0d6efd', '#198754', '#dc3545', '#212529']
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' } }
      }
    });
  }
})();
