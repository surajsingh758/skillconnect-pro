import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { createCourse, updateCourse } from '../../api/adminApi';
import { getCategories, getCourse } from '../../api/courseApi';
import { errorMessage } from '../../api/errors';

const EMPTY = { title: '', category: '', description: '', duration: '', trainer: '', fee: '' };

// Mirrors the rules in the backend CourseRequest
function validate(form) {
  if (!form.title.trim()) return 'Title is required.';
  if (form.title.length > 150) return 'Title must be at most 150 characters.';
  if (!form.category.trim()) return 'Category is required.';
  if (form.category.length > 60) return 'Category must be at most 60 characters.';
  if (form.description.length > 2000) return 'Description must be at most 2000 characters.';
  if (form.duration.length > 60) return 'Duration must be at most 60 characters.';
  if (form.trainer.length > 100) return 'Trainer must be at most 100 characters.';
  const fee = Number(form.fee);
  if (form.fee === '' || Number.isNaN(fee)) return 'Fee is required. Use 0 for a free course.';
  if (fee < 0) return 'Fee cannot be negative.';
  if (fee > 1000000) return 'Fee is too high.';
  return '';
}

export default function CourseForm() {
  const { id } = useParams();
  const editing = Boolean(id);
  const navigate = useNavigate();

  const [form, setForm] = useState(EMPTY);
  const [courseStatus, setCourseStatus] = useState(null);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(editing);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    getCategories().then(setCategories).catch(() => setCategories([]));
  }, []);

  useEffect(() => {
    if (!editing) return;
    getCourse(id)
      .then((c) => {
        setForm({
          title: c.title, category: c.category, description: c.description || '',
          duration: c.duration || '', trainer: c.trainer || '', fee: String(c.fee),
        });
        setCourseStatus(c.status);
      })
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setLoading(false));
  }, [editing, id]);

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  async function handleSubmit(event) {
    event.preventDefault();
    const problem = validate(form);
    if (problem) {
      setError(problem);
      return;
    }
    setError('');
    setSaving(true);

    const body = {
      title: form.title.trim(),
      category: form.category.trim(),
      description: form.description.trim() || null,
      duration: form.duration.trim() || null,
      trainer: form.trainer.trim() || null,
      fee: Number(form.fee),
    };

    try {
      if (editing) {
        await updateCourse(id, body);
        navigate('/admin/courses', { state: { notice: `"${body.title}" was updated.` } });
      } else {
        await createCourse(body);
        navigate('/admin/courses', {
          state: { notice: `"${body.title}" was created as a draft. Publish it when it is ready.` },
        });
      }
    } catch (err) {
      setError(errorMessage(err));
      setSaving(false);
    }
  }

  if (loading) return <p className="muted">Loading course...</p>;

  const locked = courseStatus === 'ARCHIVED';

  return (
    <div className="card form-wide">
      <h2>{editing ? 'Edit course' : 'New course'}</h2>
      {!editing && <p className="muted">New courses start as drafts. Students cannot see them until you publish.</p>}
      {locked && <div className="alert alert-warning">Archived courses cannot be edited. Restore the course first.</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={handleSubmit}>
        <fieldset disabled={locked || saving} className="plain">
          <label>
            Title
            <input value={form.title} onChange={update('title')} maxLength={150} required autoFocus />
          </label>

          <div className="form-row">
            <label>
              Category
              <input value={form.category} onChange={update('category')} maxLength={60} list="category-options" required />
              <datalist id="category-options">
                {categories.map((c) => <option key={c} value={c} />)}
              </datalist>
            </label>
            <label>
              Fee (₹, 0 for free)
              <input type="number" min="0" max="1000000" step="1" value={form.fee} onChange={update('fee')} required />
            </label>
          </div>

          <div className="form-row">
            <label>
              Trainer
              <input value={form.trainer} onChange={update('trainer')} maxLength={100} />
            </label>
            <label>
              Duration (for example 6 weeks)
              <input value={form.duration} onChange={update('duration')} maxLength={60} />
            </label>
          </div>

          <label>
            Description <span className="muted small">({form.description.length}/2000)</span>
            <textarea rows="6" value={form.description} onChange={update('description')} maxLength={2000} />
          </label>
        </fieldset>

        <div className="row-actions">
          <button className="btn" disabled={locked || saving}>
            {saving ? 'Saving...' : editing ? 'Save changes' : 'Create course'}
          </button>
          <Link className="btn btn-outline" to="/admin/courses">Cancel</Link>
        </div>
      </form>
    </div>
  );
}