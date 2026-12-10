// 1. Xác nhận trước khi gửi form
document.addEventListener('submit', event => {
  const form = event.target;
  if (!form.matches('form[data-finance-confirm]')) return;

  const message = (form.dataset.financeConfirm || '').trim();
  if (message && !window.confirm(message)) {
    event.preventDefault();
  }
});

// 2. Kiểm tra dung lượng file chứng từ (tối đa 5 MB)
document.addEventListener('change', event => {
  const input = event.target;
  if (!input.matches('input[type="file"][name="proof"]')) return;

  const maxBytes = 5 * 1024 * 1024;
  const files = Array.from(input.files || []);
  const isTooLarge = files.some(file => file.size > maxBytes);
  const errorMsg = isTooLarge ? 'Ảnh chứng từ không được vượt quá 5 MB.' : '';

  input.setCustomValidity(errorMsg);

  if (errorMsg) {
    // Nếu input đang bị ẩn (custom UI), báo alert và xóa file để tránh kẹt nút Submit
    if (input.offsetParent === null) {
      window.alert(errorMsg);
      input.value = '';
      input.setCustomValidity('');
    } else {
      input.reportValidity();
    }
  }
});