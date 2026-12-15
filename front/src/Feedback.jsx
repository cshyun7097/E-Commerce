export function Feedback({ result, empty, onRetry }) {
  if (result.error) return <p className="notice" role="alert">{result.error} {onRetry && <button className="text-button" onClick={onRetry}>다시 시도</button>}</p>
  if (!result.data) return <p className="notice" role="status">불러오는 중…</p>
  return empty ? <p className="notice">{empty}</p> : null
}

export function Pagination({ result, setPage }) {
  if (!result || result.totalPages <= 1) return null
  return <nav className="pagination" aria-label="페이지">
    <button disabled={!result.page} onClick={() => setPage(result.page - 1)}>이전</button>
    <span>{result.page + 1} / {result.totalPages}</span>
    <button disabled={!result.hasNext} onClick={() => setPage(result.page + 1)}>다음</button>
  </nav>
}
