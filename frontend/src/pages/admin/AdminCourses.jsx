import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { changeCourseStatus, deleteCourse } from '../../api/adminApi';
import { searchCourses } from '../../api/courseApi';
import { errorMessage } from '../../api/errors';
import Pagination from '../../components/Pagination';
import useDebounce from '../../hooks/useDebounce';
import { formatFee } from '../../utils/format';
import { cleanParams } from '../../utils/params';

const PAGE_SIZE = 10;

export default function AdminCourses() {
  const location = useLocation();
  const [keywordInput, setKeywordInput] = useState('');
  const keyword = useDebounce(keywordInput.trim(), 400);
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState(
    location.state?.notice ? { type: 'success', text: location.state.notice } : null,
  );
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(() => {
    setLoading(true);
    return searchCourses(cleanParams({ keyword, status, page, size: PAGE_SIZE, sort: 'id', direction: 'desc' }))
      .then((data) => { setResult(data); setError(''); })
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setLoading(false));
  }, [keyword, status, page]);

  useEffect(() => { load(); }, [load]);

  // deleted the last row of a page: step back one page
  useEffect(() => {
    if (result && result.content.length === 0 && page > 0) setPage(page - 1);
  }, [result, page]);

  async function run(course, action, successText) {
    setBusyId(course.id);
    setNotice(null);
    try {
      await action();
      setNotice({ type: 'success', text: successText });
      await load();
    } catch (err) {
      setNotice({ type: 'error', text: errorMessage(err) });
    } finally {
      setBusyId(null);
    }
  }

  const publish = (c) =>
    run(c, () => changeCourseStatus(c.id, 'PUBLISHED'), `"${c.title}" is now published and visible to students.`);

  const restore = (c) =>
    run(c, () => changeCourseStatus(c.id, 'PUBLISHED'), `"${c.title}" was restored and is published again.`);

  const archive = (c) => window.confirm(
    `Archive "${c.title}"?\n\nIt disappears from the catalog and nobody can enrol. Existing enrolments stay valid.`,
  ) && run(c, () => changeCourseStatus(c.id, 'ARCHIVED'), `"${c.title}" was archived.`);

  const remove = (c) => window.confirm(
    `Delete the draft "${c.title}" permanently? This cannot be undone.`,
  ) && run(c, () => deleteCourse(c.id), `"${c.title}" was deleted.`);

  const courses = result?.content ?? [];

  return (
    <div>
      <div className="toolbar">
        <input
          className="search" type="search" placeholder="Search courses..."
          value={keywordInput}
          onChange={(e) => { setKeywordInput(e.target.value); setPage(0); }}
        />
        <label className="field">
          Status
          <select value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
            <option value="">All statuses</option>
            <option value="DRAFT">Draft</option>
            <option value="PUBLISHED">Published</option>
            <option value="ARCHIVED">Archived</option>
          </select>
        </label>
        <Link className="btn" to="/admin/courses/new">+ New course</Link>
      </div>

      {notice && <div className={`alert alert-${notice.type}`}>{notice.text}</div>}
      {error && <div className="alert alert-error">{error}</div>}
      {!result && loading && <p className="muted">Loading courses...</p>}

      {result && (
        <div className="table-wrap">
          <table className={loading ? 'table is-loading' : 'table'}>
            <thead>
              <tr><th>ID</th><th>Title</th><th>Category</th><th>Fee</th><th>Status</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {courses.map((c) => (
                <tr key={c.id}>
                  <td>{c.id}</td>
                  <td>
                    <Link to={`/courses/${c.id}`}>{c.title}</Link>
                    <div className="muted small">{c.trainer || 'No trainer'}</div>
                  </td>
                  <td>{c.category}</td>
                  <td>{formatFee(c.fee)}</td>
                  <td><span className={`badge badge-${c.status.toLowerCase()}`}>{c.status}</span></td>
                  <td>
                    <div className="row-actions">
                      {c.status !== 'ARCHIVED' && (
                        <Link className="btn btn-outline btn-sm" to={`/admin/courses/${c.id}/edit`}>Edit</Link>
                      )}
                      {c.status === 'DRAFT' && (
                        <button className="btn btn-sm" disabled={busyId === c.id} onClick={() => publish(c)}>Publish</button>
                      )}
                      {c.status === 'ARCHIVED' && (
                        <button className="btn btn-sm" disabled={busyId === c.id} onClick={() => restore(c)}>Restore</button>
                      )}
                      {c.status !== 'ARCHIVED' && (
                        <button className="btn btn-outline btn-sm" disabled={busyId === c.id} onClick={() => archive(c)}>Archive</button>
                      )}
                      {c.status === 'DRAFT' && (
                        <button className="btn btn-outline btn-danger btn-sm" disabled={busyId === c.id} onClick={() => remove(c)}>Delete</button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {courses.length === 0 && !loading && (
                <tr><td colSpan="6" className="center muted">No courses found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      )}

      {result && <Pagination page={page} totalPages={result.totalPages} onChange={setPage} />}
    </div>
  );
}