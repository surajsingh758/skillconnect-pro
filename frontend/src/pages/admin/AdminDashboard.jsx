import { useEffect, useState } from 'react';
import { getEnrollmentStats, listUsers } from '../../api/adminApi';
import { searchCourses } from '../../api/courseApi';
import { errorMessage } from '../../api/errors';
import Price from '../../components/Price';
import TickGauge from '../../components/TickGauge';
import { formatMoney } from '../../utils/format';

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [userCount, setUserCount] = useState(null);
  const [courseCount, setCourseCount] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    getEnrollmentStats().then(setStats).catch((err) => setError(errorMessage(err)));
    listUsers({ size: 1 }).then((d) => setUserCount(d.totalElements)).catch(() => setUserCount('-'));
    searchCourses({ size: 1 }).then((d) => setCourseCount(d.totalElements)).catch(() => setCourseCount('-'));
  }, []);

  if (error) return <div className="alert alert-error">{error}</div>;

  const totals = (stats || []).reduce(
    (sum, s) => ({
      confirmed: sum.confirmed + s.confirmed,
      pending: sum.pending + s.pendingPayment,
      cancelled: sum.cancelled + s.cancelled,
      failed: sum.failed + s.failed,
      revenue: sum.revenue + Number(s.revenue),
    }),
    { confirmed: 0, pending: 0, cancelled: 0, failed: 0, revenue: 0 },
  );
  const total = totals.confirmed + totals.pending + totals.cancelled + totals.failed;
  const share = (n) => (total ? (n / total) * 100 : 0);
  const maxConfirmed = Math.max(1, ...(stats || []).map((s) => s.confirmed));

  return (
    <div>
      <div className="stat-cards">
        <div className="stat-card">
          <div className="value">{userCount ?? '...'}</div>
          <div className="label">Users</div>
        </div>
        <div className="stat-card">
          <div className="value">{courseCount ?? '...'}</div>
          <div className="label">Courses, all statuses</div>
        </div>
        <div className="stat-card">
          <div className="value">{stats ? totals.confirmed : '...'}</div>
          <div className="label">Confirmed enrolments</div>
        </div>
        <div className="stat-card">
          <div className="value">{stats ? <Price amount={totals.revenue} size="lg" free={false} /> : '...'}</div>
          <div className="label">Revenue kept</div>
        </div>
      </div>

      <div className="card gauge-panel">
        <div className="gauge-intro">
          <span className="mono-label">Enrolment outcomes</span>
          <h2>{stats ? total : '...'} enrolments</h2>
          <p className="muted">Share of all enrolments by outcome.</p>
        </div>
        <div className="gauges">
          <TickGauge value={share(totals.confirmed)} label="Confirmed" tone="accent" size={230} />
          <TickGauge value={share(totals.pending)} label="Pending" tone="amber" size={160} />
          <TickGauge value={share(totals.cancelled + totals.failed)} label="Cancelled or failed" tone="warm" size={160} />
        </div>
      </div>

      <h2>Enrolments by course</h2>
      {!stats && <p className="muted">Loading statistics...</p>}
      {stats && stats.length === 0 && <div className="card center"><p className="muted">No enrolments yet.</p></div>}

      {stats && stats.length > 0 && (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Course</th><th>Confirmed</th><th>Pending</th><th>Cancelled</th><th>Failed</th><th>Revenue</th>
              </tr>
            </thead>
            <tbody>
              {stats.map((s) => (
                <tr key={s.courseId}>
                  <td>{s.courseTitle}</td>
                  <td>
                    <div className="cell-bar">
                      <div className="bar"><span style={{ width: `${(s.confirmed / maxConfirmed) * 100}%` }} /></div>
                      {s.confirmed}
                    </div>
                  </td>
                  <td>{s.pendingPayment}</td>
                  <td>{s.cancelled}</td>
                  <td>{s.failed}</td>
                  <td>{formatMoney(s.revenue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <p className="muted small">Revenue is money from successful payments that were not refunded.</p>
    </div>
  );
}