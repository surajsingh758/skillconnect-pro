const LABELS = {
  CONFIRMED: 'Confirmed',
  PENDING_PAYMENT: 'Payment pending',
  FAILED: 'Payment failed',
  CANCELLED: 'Cancelled',
};

export default function StatusBadge({ status }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{LABELS[status] || status}</span>;
}