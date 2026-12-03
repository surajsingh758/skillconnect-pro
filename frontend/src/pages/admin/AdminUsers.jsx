import { useCallback, useEffect, useState } from 'react';
import { changeUserRole, listUsers, setUserEnabled } from '../../api/adminApi';
import { errorMessage } from '../../api/errors';
import { useAuth } from '../../auth/AuthContext';
import Pagination from '../../components/Pagination';
import useDebounce from '../../hooks/useDebounce';
import { cleanParams } from '../../utils/params';

const PAGE_SIZE = 10;

export default function AdminUsers() {
  const { user: me } = useAuth();
  const [keywordInput, setKeywordInput] = useState('');
  const keyword = useDebounce(keywordInput.trim(), 400);
  const [page, setPage] = useState(0);

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState(null);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(() => {
    setLoading(true);
    return listUsers(cleanParams({ keyword, page, size: PAGE_SIZE }))
      .then((data) => { setResult(data); setError(''); })
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setLoading(false));
  }, [keyword, page]);

  useEffect(() => { load(); }, [load]);

  // action returns the updated user, which replaces the row without reloading the page
  async function run(target, action, successText) {
    setBusyId(target.id);
    setNotice(null);
    try {
      const updated = await action();
      setResult((previous) => ({
        ...previous,
        content: previous.content.map((u) => (u.id === updated.id ? updated : u)),
      }));
      setNotice({ type: 'success', text: successText });
    } catch (err) {
      setNotice({ type: 'error', text: errorMessage(err) });
    } finally {
      setBusyId(null);
    }
  }

  function handleRoleChange(target, role) {
    if (role === target.role) return;
    if (!window.confirm(
      `Change ${target.name} from ${target.role} to ${role}?\n\nThe new role applies when they next log in or their session refreshes.`,
    )) return;
    run(target, () => changeUserRole(target.id, role), `${target.name} is now ${role}.`);
  }

  function handleToggle(target) {
    const enable = !target.enabled;
    if (!enable && !window.confirm(
      `Disable ${target.name}?\n\nThey will be logged out of every session and cannot log in again until you enable the account.`,
    )) return;
    run(
      target,
      () => setUserEnabled(target.id, enable),
      enable ? `${target.name} can log in again.` : `${target.name} was disabled.`,
    );
  }

  const users = result?.content ?? [];

  return (
    <div>
      <div className="toolbar">
        <input
          className="search" type="search" placeholder="Search by name or email..."
          value={keywordInput}
          onChange={(e) => { setKeywordInput(e.target.value); setPage(0); }}
        />
      </div>

      {notice && <div className={`alert alert-${notice.type}`}>{notice.text}</div>}
      {error && <div className="alert alert-error">{error}</div>}
      {!result && loading && <p className="muted">Loading users...</p>}

      {result && (
        <div className="table-wrap">
          <table className={loading ? 'table is-loading' : 'table'}>
            <thead>
              <tr><th>ID</th><th>Name</th><th>Email</th><th>Role</th><th>Account</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {users.map((u) => {
                const isMe = u.id === me.id;
                return (
                  <tr key={u.id}>
                    <td>{u.id}</td>
                    <td>{u.name} {isMe && <span className="badge">You</span>}</td>
                    <td>{u.email}</td>
                    <td>
                      <select
                        value={u.role}
                        disabled={isMe || busyId === u.id}
                        onChange={(e) => handleRoleChange(u, e.target.value)}
                      >
                        <option value="STUDENT">STUDENT</option>
                        <option value="ADMIN">ADMIN</option>
                      </select>
                    </td>
                    <td>
                      <span className={u.enabled ? 'badge badge-published' : 'badge badge-failed'}>
                        {u.enabled ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td>
                      {isMe ? (
                        <span className="muted small">Your own account</span>
                      ) : (
                        <button
                          className={u.enabled ? 'btn btn-outline btn-danger btn-sm' : 'btn btn-sm'}
                          disabled={busyId === u.id}
                          onClick={() => handleToggle(u)}
                        >
                          {u.enabled ? 'Disable' : 'Enable'}
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
              {users.length === 0 && !loading && (
                <tr><td colSpan="6" className="center muted">No users found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      )}

      {result && <Pagination page={page} totalPages={result.totalPages} onChange={setPage} />}
    </div>
  );
}