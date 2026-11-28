import { useEffect, useState } from 'react';
import { authClient, courseClient } from '../api/clients';
import { errorMessage } from '../api/errors';
import { useAuth } from '../auth/AuthContext';

export default function Home() {
  const { user } = useAuth();
  const [courses, setCourses] = useState([]);
  const [profile, setProfile] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    courseClient.get('/api/courses', { params: { size: 3 } })
      .then((res) => setCourses(res.data.content))
      .catch((err) => setError(errorMessage(err)));
  }, []);

  useEffect(() => {
    if (!user) {
      setProfile(null);
      return;
    }
    authClient.get('/api/auth/me')
      .then((res) => setProfile(res.data))
      .catch(() => setProfile(null));
  }, [user]);

  return (
    <div>
      <h1>{user ? `Hello, ${user.name}` : 'Welcome to SkillConnect Pro'}</h1>
      <p className="muted">The course catalog arrives in the next step. For now, this checks that everything is connected.</p>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <h3>Latest courses (from course-service)</h3>
        {courses.length === 0 && !error && <p className="muted">No courses yet.</p>}
        <ul>
          {courses.map((c) => (
            <li key={c.id}>{c.title} <span className="muted">· {c.category} · Rs. {c.fee}</span></li>
          ))}
        </ul>
      </div>

      {profile && (
        <div className="card">
          <h3>Your profile (from auth-service, using your token)</h3>
          <p>{profile.name} · {profile.email} · {profile.role}</p>
        </div>
      )}
    </div>
  );
}