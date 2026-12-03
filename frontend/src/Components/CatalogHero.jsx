import Discs from './Discs';

function Count({ value }) {
  const text = String(value ?? 0).padStart(2, '0');
  const lead = text.match(/^0*/)[0];          // leading zeros are shown dim
  return (
    <div className="count">
      <span className="lead">{lead}</span>{text.slice(lead.length)}
    </div>
  );
}

export default function CatalogHero({ total, isAdmin }) {
  return (
    <section className="hero">
      <Discs />
      <div className="hero-copy">
        <div className="eyebrow"><span className="port on" /> LIVE CATALOG</div>
        <h1>Courses<sup>°</sup></h1>
        <p className="muted">
          Practical courses taught by people who do the work. Pick one, pay once, start today.
          {isAdmin && ' As an admin you also see draft and archived courses.'}
        </p>
      </div>

      <div className="hero-count">
        <Count value={total} />
        <div className="mono-label">courses match</div>
      </div>
    </section>
  );
}