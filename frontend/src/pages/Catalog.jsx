import { useCallback, useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { getCategories, searchCourses } from '../api/courseApi';
import { errorMessage } from '../api/errors';
import { useAuth } from '../auth/AuthContext';
import  CourseCard  from '../components/CourseCard';
import Pagination from '../components/Pagination';
import useDebounce from '../hooks/useDebounce';
import CatalogHero from '../components/CatalogHero';

const PAGE_SIZE = 9;

const ORDERS = {
  newest: { label: 'Newest first', sort: 'id', direction: 'desc' },
  oldest: { label: 'Oldest first', sort: 'id', direction: 'asc' },
  title: { label: 'Title A to Z', sort: 'title', direction: 'asc' },
  'fee-asc': { label: 'Fee: low to high', sort: 'fee', direction: 'asc' },
  'fee-desc': { label: 'Fee: high to low', sort: 'fee', direction: 'desc' },
};

function cleanParams(params) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
}

export default function Catalog() {
  const { isAdmin } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  // The URL is the single source of truth for the filters
  const keyword = searchParams.get('keyword') || '';
  const category = searchParams.get('category') || '';
  const minFee = searchParams.get('minFee') || '';
  const maxFee = searchParams.get('maxFee') || '';
  const status = searchParams.get('status') || '';
  const order = ORDERS[searchParams.get('order')] ? searchParams.get('order') : 'newest';
  const page = Math.max(0, parseInt(searchParams.get('page') || '0', 10) || 0);

  // What the user is typing right now (committed to the URL after a short pause)
  const [keywordInput, setKeywordInput] = useState(keyword);
  const [minFeeInput, setMinFeeInput] = useState(minFee);
  const [maxFeeInput, setMaxFeeInput] = useState(maxFee);
  const [feeError, setFeeError] = useState('');

  const [categories, setCategories] = useState([]);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const updateParams = useCallback((changes, resetPage = true) => {
    setSearchParams((previous) => {
      const next = new URLSearchParams(previous);
      Object.entries(changes).forEach(([key, value]) => {
        if (value === '' || value == null) next.delete(key);
        else next.set(key, value);
      });
      if (resetPage) next.delete('page');
      return next;
    }, { replace: true });
  }, [setSearchParams]);

  // ---- keyword: input <-> URL, with a debounce
  const debouncedKeyword = useDebounce(keywordInput, 400);
  const committedKeyword = useRef(keyword);

  useEffect(() => {
    // the URL changed from outside (for example "Clear filters"): update the input
    if (keyword !== committedKeyword.current) {
      committedKeyword.current = keyword;
      setKeywordInput(keyword);
    }
  }, [keyword]);

  useEffect(() => {
    const trimmed = debouncedKeyword.trim();
    if (trimmed !== committedKeyword.current) {
      committedKeyword.current = trimmed;
      updateParams({ keyword: trimmed });
    }
  }, [debouncedKeyword, updateParams]);

  // ---- categories for the dropdown (once)
  useEffect(() => {
    getCategories().then(setCategories).catch(() => setCategories([]));
  }, []);

  // ---- load courses whenever the URL filters change
  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError('');

    const { sort, direction } = ORDERS[order];
    searchCourses(cleanParams({
      keyword, category, minFee, maxFee,
      status: isAdmin ? status : '',
      page, size: PAGE_SIZE, sort, direction,
    }))
      .then((data) => { if (!cancelled) setResult(data); })
      .catch((err) => { if (!cancelled) setError(errorMessage(err)); })
      .finally(() => { if (!cancelled) setLoading(false); });

    return () => { cancelled = true; };
  }, [keyword, category, minFee, maxFee, status, order, page, isAdmin]);

  function applyFees() {
    if (minFeeInput !== '' && maxFeeInput !== '' && Number(minFeeInput) > Number(maxFeeInput)) {
      setFeeError('Minimum fee cannot be greater than the maximum fee.');
      return;
    }
    setFeeError('');
    updateParams({ minFee: minFeeInput, maxFee: maxFeeInput });
  }

  function clearFilters() {
    setKeywordInput('');
    setMinFeeInput('');
    setMaxFeeInput('');
    setFeeError('');
    setSearchParams({}, { replace: true });
  }

  function goToPage(newPage) {
    updateParams({ page: String(newPage) }, false);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  const hasFilters = keyword || category || minFee || maxFee || status || order !== 'newest';
  const courses = result?.content ?? [];

  return (
    <div>
           <CatalogHero total={result?.totalElements} isAdmin={isAdmin} />

      <div className="card filters">
        <input
          className="search"
          type="search"
          placeholder="Search by title, description or trainer..."
          value={keywordInput}
          onChange={(e) => setKeywordInput(e.target.value)}
        />

        <div className="filter-row">
          <label className="field">
            Category
            <select value={category} onChange={(e) => updateParams({ category: e.target.value })}>
              <option value="">All categories</option>
              {categories.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </label>

          <label className="field">
            Min fee (₹)
            <input
              type="number" min="0" value={minFeeInput}
              onChange={(e) => setMinFeeInput(e.target.value)}
              onBlur={applyFees}
              onKeyDown={(e) => e.key === 'Enter' && applyFees()}
            />
          </label>

          <label className="field">
            Max fee (₹)
            <input
              type="number" min="0" value={maxFeeInput}
              onChange={(e) => setMaxFeeInput(e.target.value)}
              onBlur={applyFees}
              onKeyDown={(e) => e.key === 'Enter' && applyFees()}
            />
          </label>

          <label className="field">
            Sort by
            <select value={order} onChange={(e) => updateParams({ order: e.target.value })}>
              {Object.entries(ORDERS).map(([key, o]) => <option key={key} value={key}>{o.label}</option>)}
            </select>
          </label>

          {isAdmin && (
            <label className="field">
              Status
              <select value={status} onChange={(e) => updateParams({ status: e.target.value })}>
                <option value="">All statuses</option>
                <option value="DRAFT">Draft</option>
                <option value="PUBLISHED">Published</option>
                <option value="ARCHIVED">Archived</option>
              </select>
            </label>
          )}

          {hasFilters && (
            <button className="btn btn-outline" onClick={clearFilters}>Clear filters</button>
          )}
        </div>

        {feeError && <div className="alert alert-error">{feeError}</div>}
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {result && (
        <p className="muted">
          {result.totalElements === 0
            ? 'No courses found'
            : `Showing ${page * PAGE_SIZE + 1}-${page * PAGE_SIZE + courses.length} of ${result.totalElements} courses`}
        </p>
      )}

      {!result && loading && <p className="muted">Loading courses...</p>}

      <div className={loading && result ? 'course-grid is-loading' : 'course-grid'}>
        {courses.map((course) => <CourseCard key={course.id} course={course} />)}
      </div>

      {result && courses.length === 0 && !loading && !error && (
        <div className="card center">
          <p>No courses match your filters.</p>
          {hasFilters && <button className="btn" onClick={clearFilters}>Clear filters</button>}
        </div>
      )}

      {result && (
        <Pagination page={page} totalPages={result.totalPages} onChange={goToPage} />
      )}
    </div>
  );
}