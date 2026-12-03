// ₹1,499.00 with muted decimals. Free courses read "Free".
export default function Price({ amount, size = 'md', free = true }) {
  const value = Number(amount);

  if (free && value === 0) {
    return <span className={`price price-${size} is-free`}>Free</span>;
  }

  const [whole, decimals] = value.toFixed(2).split('.');
  return (
    <span className={`price price-${size}`}>
      <span className="cur">₹</span>
      {Number(whole).toLocaleString('en-IN')}
      <span className="dec">.{decimals}</span>
    </span>
  );
}