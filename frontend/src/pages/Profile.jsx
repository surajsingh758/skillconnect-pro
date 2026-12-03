import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { changePassword, getMe } from '../api/profileApi';
import { errorMessage } from '../api/errors';
import { useAuth } from '../auth/AuthContext';
import { setFlash } from '../utils/flash';

export default function Profile() {
  const { logout } = useAuth();
  const navigate = useNavigate();
  const [me, setMe] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [form, setForm] = useState({ current: '', next: '', confirm: '' });
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    getMe().then(setMe).catch((err) => setLoadError(errorMessage(err)));
  }, []);

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    if (form.next.length < 6) return setError('The new password must be at least 6 characters.');
    if (form.next === form.current) return setError('The new password must be different from the current one.');
    if (form.next !== form.confirm) return setError('The new passwords do not match.');

    setSaving(true);
    try {
      await changePassword(form.current, form.next);
      // The server ended every session, including this one, so log in again with the new password
      setFlash('success', 'Password changed. Please log in with your new password.');
      await logout();
      navigate('/login', { replace: true });
    } catch (err) {
      setError(errorMessage(err));
      setSaving(false);
    }
  }

  return (
    <div>
      <h1>My profile</h1>

      <div className="profile-grid">
        <div className="card">
          <h3>Account</h3>
          {loadError && <div className="alert alert-error">{loadError}</div>}
          {!me && !loadError && <p className="muted">Loading...</p>}
          {me && (
            <dl className="profile-list">
              <dt>Name</dt><dd>{me.name}</dd>
              <dt>Email</dt><dd>{me.email}</dd>
              <dt>Role</dt><dd><span className="badge">{me.role}</span></dd>
              <dt>Account</dt><dd>{me.enabled ? 'Active' : 'Disabled'}</dd>
            </dl>
          )}
        </div>

        <div className="card">
          <h3>Change password</h3>
          <p className="muted small">You will be logged out everywhere and need to log in again.</p>
          {error && <div className="alert alert-error">{error}</div>}

          <form onSubmit={handleSubmit}>
            <label>
              Current password
              <input type="password" value={form.current} onChange={update('current')} required />
            </label>
            <label>
              New password
              <input type="password" value={form.next} onChange={update('next')} required />
            </label>
            <label>
              Confirm new password
              <input type="password" value={form.confirm} onChange={update('confirm')} required />
            </label>
            <button className="btn" disabled={saving}>
              {saving ? 'Saving...' : 'Change password'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}