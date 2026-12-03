import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getEnrollmentStats, listEnrollments } from '../../api/adminApi';
import { errorMessage } from '../../api/errors';
import Pagination from '../../components/Pagination';
import StatusBadge from '../../components/StatusBadge';
import useDebounce from '../../hooks/useDebounce';
import { formatDateTime, formatFee } from '../../utils/format';
import { cleanParams } from '../../utils/params';

const PAGE_SIZE = 10;

export default function AdminEnrollments() {
  const [courseOptions, setCourseOptions] = useState([]);
  const [courseId, setCourseId] = useState('');
  const [status, setStatus] = useState('');
  const [studentInput, setStudentInput] = useState('');
  const studentId = useDebounce(studentInput.trim(), 400);
  const [page, setPage] = useState(0);

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // the course dropdown lists every course that has at least one enrolment
  useEffect(() => {
    getEnrollmentStats()
      .then((stats) => setCourseOptions(stats.map((s) => ({ id: s.courseId, title: s.courseTitle }))))
      .catch(() => setCourseOptions([]));
  }, []);

  const load = useCallback(() => {
    setLoading(true);
    return listEnrollments(cleanParams({ courseId, status, studentId, page, size: PAGE_SIZE }))
      .then((data) => { setResult(data); setError(''); })
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setLoading(false));
  }, [courseId, status, studentId, page]);

  useEffect(() => { load(); }, [load]);

  const rows = result?.content ?? [];

  return (
    <div>
      <div className="toolbar">
        <label className="field">
          Course
          <select value={courseId} onChange={(e) => { setCourseId(e.target.value); setPage(0); }}>
            <option value="">All courses</option>
            {courseOptions.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
          </select>
        </label>

        <label className="field">
          Status
          <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            <option value="CONFIRMED">Confirmed</option>
            <option value="PENDING_PAYMENT">Payment pending</option>
            <option value="CANCELLED">Cancelled</option>
            <option value="FAILED">Failed</option>
          </select>
        </label>

        <label className="field">
          Student ID
          <input
            type="number" min="1" value={studentInput}
            onChange={(e) => { setStudentInput(e.target.value); setPage(0); }}
          />
        </label>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {!result && loading && <p className="muted">Loading enrolments...</p>}

      {result && (
        <>
          <p className="muted">{result.totalElements} enrolment{result.totalElements === 1 ? '' : 's'}</p>
          <div className="table-wrap">
            <table className={loading ? 'table is-loading' : 'table'}>
              <thead>
                <tr><th>ID</th><th>Student</th><th>Course</th><th>Amount</th><th>Status</th><th>Payment</th><th>Date</th></tr>
              </thead>
              <tbody>
                {rows.map((e) => (
                  <tr key={e.id}>
                    <td>{e.id}</td>
                    <td>#{e.studentId}</td>
                    <td><Link to={`/courses/${e.courseId}`}>{e.courseTitle}</Link></td>
                    <td>{formatFee(e.amount)}</td>
                    <td><StatusBadge status={e.status} /></td>
                    <td>{e.paymentStatus ? e.paymentStatus.toLowerCase() : '-'}</td>
                    <td>{formatDateTime(e.enrollmentDate)}</td>
                  </tr>
                ))}
                {rows.length === 0 && !loading && (
                  <tr><td colSpan="7" className="center muted">No enrolments match these filters.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {result && <Pagination page={page} totalPages={result.totalPages} onChange={setPage} />}
    </div>
  );
}