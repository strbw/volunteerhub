// Chỉ xác nhận thao tác và kiểm tra sớm dung lượng; máy chủ vẫn kiểm tra lại.
document.querySelectorAll('form[data-finance-confirm]').forEach(form => {
  form.addEventListener('submit', event => {
    if (!window.confirm(form.dataset.financeConfirm)) event.preventDefault();
  });
});
document.querySelectorAll('input[type="file"][name="proof"]').forEach(input => {
  input.addEventListener('change', () => {
    input.setCustomValidity(input.files[0]?.size > 5 * 1024 * 1024 ? 'Ảnh chứng từ không được vượt quá 5 MB.' : '');
    input.reportValidity();
  });
});
