// Radial tick gauge. value is 0-100. tone: 'accent' | 'warm' | 'amber'
export default function TickGauge({ value, label, tone = 'accent', size = 200 }) {
  const TICKS = 64;
  const START = 135;      // degrees: bottom-left
  const SWEEP = 270;      // leaves the gap at the bottom
  const R_IN = 80;
  const R_OUT = 100;

  const pct = Math.max(0, Math.min(100, Number.isFinite(value) ? value : 0));
  const litCount = Math.round((pct / 100) * TICKS);

  const off = [];
  const on = [];
  for (let i = 0; i < TICKS; i++) {
    const angle = ((START + (SWEEP * i) / (TICKS - 1)) * Math.PI) / 180;
    const line = (
      <line
        key={i}
        x1={110 + R_IN * Math.cos(angle)} y1={110 + R_IN * Math.sin(angle)}
        x2={110 + R_OUT * Math.cos(angle)} y2={110 + R_OUT * Math.sin(angle)}
        className={i < litCount ? `tick on ${tone}` : 'tick'}
        style={i < litCount ? { animationDelay: `${i * 14}ms` } : undefined}
      />
    );
    (i < litCount ? on : off).push(line);
  }

  return (
    <figure className="gauge" style={{ '--g': `${size}px`, width: size }}>
      <svg viewBox="0 0 220 220" role="img" aria-label={`${label}: ${Math.round(pct)} percent`}>
        <g>{off}</g>
        <g className={`glow ${tone}`}>{on}</g>
      </svg>
      <div className="gauge-center">
        <div className="gauge-value">{Math.round(pct)}<span>%</span></div>
        <div className="gauge-label">{label}</div>
      </div>
    </figure>
  );
}