import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getMyEnrollments, payForEnrollment } from '../api/enrollmentApi';
import { errorMessage } from '../api/errors';
import Discs from '../components/Discs';
import FlowSteps from '../components/FlowSteps';
import Price from '../components/Price';
import { formatFee } from '../utils/format';

const METHODS = [
  { value: 'UPI', label: 'UPI' },
  { value: 'CARD', label: 'Card' },
  { value: 'NETBANKING', label: 'Net banking' },
];

function CheckoutShell({ stage, children }) {
  return (
    <div className="checkout">
      <div className="checkout-left">
        <Discs />
        <div className="eyebrow"><span className="port on" /> SECURE CHECKOUT · DEMO</div>
        <h1>Checkout<sup>°</sup></h1>
        <FlowSteps stage={stage} />
      </div>
      <div className="panel-light checkout-panel">{children}</div>
    </div>
  );
}

const ArrowDown = () => (
  <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
    <path d="M7 2v10M2.5 7.5 7 12l4.5-4.5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
  </svg>
);

export default function Payment() {
  const { enrollmentId } = useParams();
  const [enrollment, setEnrollment] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [method, setMethod] = useState('UPI');
  const [simulateFailure, setSimulateFailure] = useState(false);
  const [paying, setPaying] = useState(false);
  const [error, setError] = useState('');
  const [outcome, setOutcome] = useState(null);   // the enrollment returned by the pay call

  useEffect(() => {
    getMyEnrollments()
      .then((list) => {
        const found = list.find((e) => String(e.id) === enrollmentId);
        if (found) setEnrollment(found);
        else setLoadError('We could not find this enrolment.');
      })
      .catch((err) => setLoadError(errorMessage(err)));
  }, [enrollmentId]);

  async function handlePay(event) {
    event.preventDefault();
    setError('');
    setPaying(true);
    try {
      setOutcome(await payForEnrollment(enrollment.id, method, simulateFailure));
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setPaying(false);
    }
  }

  if (loadError) {
    return (
      <div className="card form-card center">
        <div className="alert alert-error">{loadError}</div>
        <Link className="btn" to="/my-enrollments">Go to My Enrollments</Link>
      </div>
    );
  }
  if (!enrollment) return <p className="muted">Loading payment details...</p>;

  if (outcome?.status === 'CONFIRMED') {
    return (
      <CheckoutShell stage="success">
        <span className="mono-label">Payment received</span>
        <div className="swap-amount"><Price amount={outcome.amount} size="xl" free={false} /></div>
        <div className="swap-divider"><span className="swap-arrow"><ArrowDown /></span></div>
        <div className="swap-field">
          <span className="mono-label">You are enrolled in</span>
          <div className="swap-get">{outcome.courseTitle}</div>
          <span className="mono-label">Order {outcome.paymentOrderId}</span>
        </div>
        <Link className="btn btn-block" to="/my-enrollments">Go to My Enrollments</Link>
        <Link className="btn btn-outline btn-block" to="/">Browse more courses</Link>
      </CheckoutShell>
    );
  }

  if (outcome?.status === 'FAILED') {
    return (
      <CheckoutShell stage="failed">
        <h2>Payment failed</h2>
        <div className="alert alert-error">Your payment did not go through, so you are not enrolled yet.</div>
        <Link className="btn btn-block" to={`/courses/${outcome.courseId}`}>Try again</Link>
        <Link className="btn btn-outline btn-block" to="/my-enrollments">My Enrollments</Link>
      </CheckoutShell>
    );
  }

  if (enrollment.status !== 'PENDING_PAYMENT') {
    return (
      <CheckoutShell stage="pay">
        <h2>Nothing to pay</h2>
        <div className="alert alert-warning">
          This enrolment is not waiting for payment (status: {enrollment.status}).
        </div>
        <Link className="btn btn-block" to="/my-enrollments">Go to My Enrollments</Link>
      </CheckoutShell>
    );
  }

  return (
    <CheckoutShell stage="pay">
      <div className="segmented" role="group" aria-label="Payment method">
        {METHODS.map((m) => (
          <button
            key={m.value} type="button"
            className={method === m.value ? 'active' : ''}
            onClick={() => setMethod(m.value)}
          >
            {m.label}
          </button>
        ))}
      </div>

      <div className="swap-field">
        <span className="mono-label">You pay</span>
        <div className="swap-amount"><Price amount={enrollment.amount} size="xl" free={false} /></div>
      </div>

      <div className="swap-divider"><span className="swap-arrow"><ArrowDown /></span></div>

      <div className="swap-field">
        <span className="mono-label">You get</span>
        <div className="swap-get">{enrollment.courseTitle}</div>
        <span className="mono-label">Full refund within 7 days</span>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={handlePay}>
        <label className="radio demo-toggle">
          <input type="checkbox" checked={simulateFailure} onChange={(e) => setSimulateFailure(e.target.checked)} />
          Demo: simulate a failed payment
        </label>
        <button className="btn btn-block" disabled={paying}>
          {paying ? 'Processing...' : `Pay ${formatFee(enrollment.amount)}`}
        </button>
      </form>

      <p className="muted center small">Demo payment. No real money is charged.</p>
    </CheckoutShell>
  );
}