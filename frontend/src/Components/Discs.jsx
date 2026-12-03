// Decorative glass discs (pure CSS). The parent decides where they sit.
export default function Discs() {
  return (
    <div className="discs" aria-hidden="true">
      <span className="disc" /><span className="disc" /><span className="disc" />
      <span className="disc" /><span className="disc" />
    </div>
  );
}