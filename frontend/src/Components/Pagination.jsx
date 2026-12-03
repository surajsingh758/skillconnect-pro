// page is 0-based, exactly like the backend
export default function Pagination({ page, totalPages, onChange }) {
  if (totalPages <= 1) return null;

  // first page, last page, and the pages around the current one
  const items = [];
  for (let i = 0; i < totalPages; i++) {
    if (i === 0 || i === totalPages - 1 || Math.abs(i - page) <= 1) {
      items.push(i);
    } else if (items[items.length - 1] !== '...') {
      items.push('...');
    }
  }

  return (
    <nav className="pagination">
      <button className="btn btn-outline" disabled={page === 0} onClick={() => onChange(page - 1)}>
        Previous
      </button>

      {items.map((item, index) =>
        item === '...' ? (
          <span key={`gap-${index}`} className="muted">…</span>
        ) : (
          <button
            key={item}
            className={item === page ? 'btn' : 'btn btn-outline'}
            onClick={() => onChange(item)}
          >
            {item + 1}
          </button>
        ),
      )}

      <button className="btn btn-outline" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)}>
        Next
      </button>
    </nav>
  );
}