import Discs from './Discs';

export default function AuthShell({ title, subtitle, children }) {
  return (
    <div className="auth">
      <div className="auth-left">
        <Discs />
        <div className="eyebrow"><span className="port on" /> SKILLCONNECT PRO</div>
        <h1>Skill<br />Connect<sup>°</sup></h1>
        <p className="muted">Courses, payments and enrolments in one place.</p>
      </div>

      <div className="panel-light auth-panel">
        <h2>{title}</h2>
        {subtitle && <p className="muted">{subtitle}</p>}
        {children}
      </div>
    </div>
  );
}