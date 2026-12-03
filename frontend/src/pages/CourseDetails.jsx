import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { getCourse } from '../api/courseApi';
import { enroll, getMyEnrollments } from '../api/enrollmentApi';
import { errorMessage } from '../api/errors';
import { useAuth } from '../auth/AuthContext';
import { formatDate, formatFee } from '../utils/format';
import Price from '../components/Price';

export default function CourseDetails() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { user, isAdmin } = useAuth();

  const [course, setCourse] = useState(null);
  const [error, setError] = useState('');
  const [notFound, setNotFound] = useState(false);

  const [enrollment, setEnrollment] = useState(null);   // this student's enrolment for this course, if any
  const [enrolling, setEnrolling] = useState(false);
  const [actionError, setActionError] = useState('');

  useEffect(() => {
    let cancelled = false;
    setCourse(null);
    setError('');
    setNotFound(false);

    getCourse(id)
      .then((data) => { if (!cancelled) setCourse(data); })
      .catch((err) => {
        if (cancelled) return;
        if (err.response?.status === 404) setNotFound(true);
        else setError(errorMessage(err));
      });

    return () => { cancelled = true; };
  }, [id, user]);   // reload after login or logout: an admin may see more than a student

  const loadEnrollment = useCallback(() => {
    if (!user || isAdmin) {
      setEnrollment(null);
      return Promise.resolve();
    }
    return getMyEnrollments()
      .then((list) => setEnrollment(list.find((e) => e.courseId === Number(id)) || null))
      .catch(() => setEnrollment(null));
  }, [user, isAdmin, id]);

  useEffect(() => { loadEnrollment(); }, [loadEnrollment]);

  async function handleEnrol() {
    setActionError('');
    setEnrolling(true);
    try {
      const result = await enroll(course.id);
      setEnrollment(result);
      if (result.status === 'PENDING_PAYMENT') {
        navigate(`/pay/${result.id}`);
      }
    } catch (err) {
      setActionError(errorMessage(err));
      loadEnrollment();   // the state may have changed elsewhere, for example enrolled in another tab
    } finally {
      setEnrolling(false);
    }
  }

  if (notFound) {
    return (
      <div className="card center">
        <h2>Course not available</h2>
        <p className="muted">This course does not exist or is not open for enrolment.</p>
        <Link className="btn" to="/">Back to courses</Link>
      </div>
    );
  }
  if (error) return <div className="alert alert-error">{error}</div>;
  if (!course) return <p className="muted">Loading course...</p>;

  const published = course.status === 'PUBLISHED';
  const isFree = Number(course.fee) === 0;

  function renderAction() {
    if (!user) {
      return (
        <Link className="btn btn-block" to="/login" state={{ from: location }}>
          Log in to enrol
        </Link>
      );
    }
    if (isAdmin) return <p className="muted">Admins manage courses from the Admin area.</p>;
    if (!published) return <p className="muted">This course is not open for enrolment.</p>;

    const status = enrollment?.status;
    if (status === 'CONFIRMED') {
      return (
        <>
          <div className="alert alert-success">You are enrolled in this course.</div>
          <Link className="btn btn-outline btn-block" to="/my-enrollments">View my enrolments</Link>
        </>
      );
    }
    if (status === 'PENDING_PAYMENT') {
      return (
        <>
          <div className="alert alert-warning">Payment is pending for this course.</div>
          <Link className="btn btn-block" to={`/pay/${enrollment.id}`}>Complete payment</Link>
        </>
      );
    }
    return (
      <>
        {status === 'FAILED' && <div className="alert alert-warning">Your last payment failed. You can try again.</div>}
        {status === 'CANCELLED' && <div className="alert alert-warning">You cancelled this enrolment earlier. You can enrol again.</div>}
        {actionError && <div className="alert alert-error">{actionError}</div>}
        <button className="btn btn-block" onClick={handleEnrol} disabled={enrolling}>
          {enrolling ? 'Enrolling...' : isFree ? 'Enrol for free' : `Enrol for ${formatFee(course.fee)}`}
        </button>
      </>
    );
  }

  return (
    <div>
      <Link to="/" className="muted">← All courses</Link>

      <div className="details">
        <div className="card details-main">
          <div className="badges">
            <span className="badge">{course.category}</span>
            {!published && <span className={`badge badge-${course.status.toLowerCase()}`}>{course.status}</span>}
          </div>
          <h1>{course.title}</h1>
          <p className="description">{course.description || 'No description yet.'}</p>
        </div>

        <aside className="card details-side">
            <Price amount={course.fee} size="xl" />

          <dl>
            <dt>Trainer</dt><dd>{course.trainer || 'To be announced'}</dd>
            <dt>Duration</dt><dd>{course.duration || '-'}</dd>
            <dt>Category</dt><dd>{course.category}</dd>
            {course.updatedAt && (<><dt>Last updated</dt><dd>{formatDate(course.updatedAt)}</dd></>)}
          </dl>

          {renderAction()}
        </aside>
      </div>
    </div>
  );
}