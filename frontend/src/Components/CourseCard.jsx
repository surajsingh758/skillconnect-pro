import { Link } from 'react-router-dom';
import Price from './Price';

export default function CourseCard({ course }) {
  const portClass = course.status === 'PUBLISHED' ? 'on' : course.status === 'DRAFT' ? 'amber' : '';

  return (
    <Link to={`/courses/${course.id}`} className="course-card">
      <div className="card-head">
        <span className={`port ${portClass}`} aria-hidden="true" />
        <span className="mono-label">{course.category}</span>
        {course.status !== 'PUBLISHED' && (
          <span className={`badge badge-${course.status.toLowerCase()}`}>{course.status}</span>
        )}
        <span className="mono-label id">#{String(course.id).padStart(3, '0')}</span>
      </div>

      <h3>{course.title}</h3>
      <p className="muted clamp">{course.description || 'No description yet.'}</p>

      <div className="card-foot">
        <div className="meta">
          <div>{course.trainer || 'Trainer TBA'}</div>
          {course.duration && <div>{course.duration}</div>}
        </div>
        <Price amount={course.fee} size="md" />
      </div>
    </Link>
  );
}