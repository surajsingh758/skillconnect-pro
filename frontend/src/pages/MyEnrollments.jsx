import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { cancelEnrollment, getMyEnrollments } from '../api/enrollmentApi';
import { errorMessage } from '../api/errors';
import StatusBadge from '../components/StatusBadge';
import { formatDateTime, formatFee } from '../utils/format';

// Must match app.refund-window-days in enrollment-service
const REFUND_WINDOW_DAYS = 7;

const FILTERS = [
  { key: 'ALL', label: 'All' },
  { key: 'CONFIRMED', label: 'Confirmed' },
  { key: 'PENDING_PAYMENT', label: 'Payment pending' },
  { key: 'CANCELLED', label: 'Cancelled' },
  { key: 'FAILED', label: 'Failed' },
];

function isPaidAndConfirmed(item) {
  return item.status === 'CONFIRMED' && Number(item.amount) > 0 && item.paymentStatus === 'SUCCESS';
}

function refundEligible(item) {
  const ageMs = Date.now() - new Date(item.enrollmentDate).getTime();
  return isPaidAndConfirmed(item) && ageMs < REFUND_WINDOW_DAYS * 24 * 60 * 60 * 1000;
}

function cancelPrompt(item) {
  let text = `Cancel your enrolment in "${item.courseTitle}"?`;
  if (isPaidAndConfirmed(item)) {
    text += refundEligible(item)
      ? ` You will be refunded ${formatFee(item.amount)}.`
      : ` This is outside the ${REFUND_WINDOW_DAYS}-day refund window, so no refund will be issued.`;
  }
  return text;
}

export default function MyEnrollments() {
  const [items, setItems] = useState(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState(null);       // { type: 'success' | 'error', text }
  const [filter, setFilter] = useState('ALL');
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    getMyEnrollments()
      .then(setItems)
      .catch((err) => setError(errorMessage(err)));
  }, []);

  async function handleCancel(item) {
    if (!window.confirm(cancelPrompt(item))) return;
    setBusyId(item.id);
    setNotice(null);
    try {
      const updated = await cancelEnrollment(item.id);
      setItems((previous) => previous.map((e) => (e.id === updated.id ? updated : e)));
      setNotice({
        type: 'success',
        text: updated.paymentStatus === 'REFUNDED'
          ? `Enrolment cancelled. ${formatFee(updated.amount)} has been refunded.`
          : 'Enrolment cancelled.',
      });
    } catch (err) {
      setNotice({ type: 'error', text: errorMessage(err) });
    } finally {
      setBusyId(null);
    }
  }

  if (error) return <div className="alert alert-error">{error}</div>;
  if (!items) return <p className="muted">Loading your enrolments...</p>;

  const visible = filter === 'ALL' ? items : items.filter((e) => e.status === filter);

  return (
    <div>
      <h1>My Enrollments</h1>

      {notice && <div className={`alert alert-${notice.type}`}>{notice.text}</div>}

      {items.length === 0 ? (
        <div className="card center">
          <p>You have not enrolled in any courses yet.</p>
          <Link className="btn" to="/">Browse courses</Link>
        </div>
      ) : (
        <>
          <div className="tabs">
            {FILTERS.map((f) => (
              <button
                key={f.key}
                className={filter === f.key ? 'tab active' : 'tab'}
                onClick={() => setFilter(f.key)}
              >
                {f.label}
              </button>
            ))}
          </div>

          {visible.length === 0 && <p className="muted">Nothing here.</p>}

          {visible.map((item) => (
            <div key={item.id} className="card enrollment">
              <div className="enrollment-info">
                <h3><Link to={`/courses/${item.courseId}`}>{item.courseTitle}</Link></h3>
                <p className="muted">
                  Enrolled on {formatDateTime(item.enrollmentDate)} · {formatFee(item.amount)}
                  {item.paymentStatus && ` · payment ${item.paymentStatus.toLowerCase()}`}
                </p>
              </div>

              <div className="enrollment-actions">
                <StatusBadge status={item.status} />
                {item.status === 'PENDING_PAYMENT' && (
                  <Link className="btn" to={`/pay/${item.id}`}>Pay now</Link>
                )}
                {(item.status === 'CONFIRMED' || item.status === 'PENDING_PAYMENT') && (
                  <button
                    className="btn btn-outline btn-danger"
                    disabled={busyId === item.id}
                    onClick={() => handleCancel(item)}
                  >
                    {busyId === item.id ? 'Cancelling...' : 'Cancel'}
                  </button>
                )}
              </div>
            </div>
          ))}
        </>
      )}
    </div>
  );
}