export function formatFee(fee) {
  const amount = Number(fee);
  return amount === 0 ? 'Free' : `₹${amount.toLocaleString('en-IN')}`;
}

export function formatDate(value) {
  if (!value) return '';
  return new Date(value).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

export function formatDateTime(value) {
  if (!value) return '';
  return new Date(value).toLocaleString('en-IN', {
    day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit',
  });
}
// Like formatFee, but zero shows as ₹0 instead of "Free" (for revenue and totals)
export function formatMoney(amount) {
  return `₹${Number(amount).toLocaleString('en-IN')}`;
}