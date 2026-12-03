import { useEffect, useState } from 'react'
import { ClipboardList, Search } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { AuditLog, PagedResponse } from '../types'
import { PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime } from '../lib/format'

export function AuditPage() {
  const [page, setPage] = useState<PagedResponse<AuditLog> | null>(null)
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<AuditLog>>('/api/audit-logs', { params: { page: pageNumber, size: 15, sort: 'createdAt,desc' } })
      setPage(response.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber])

  const items = page?.content.filter((log) => !search || `${log.actorEmail} ${log.action} ${log.entityType} ${log.details}`.toLowerCase().includes(search.toLowerCase()))

  return (
    <div className="stack">
      <PageHeader title="Audit trail" subtitle="Immutable record of security-relevant and business-critical actions." />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Filter audit entries" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th><th>IP</th><th>Time</th></tr></thead>
              <tbody>
                {items?.map((log) => (
                  <tr key={log.id}>
                    <td>{log.actorEmail || 'system'}</td>
                    <td><span className="audit-action"><ClipboardList size={14} />{log.action}</span></td>
                    <td><strong>{log.entityType}</strong><span className="sub mono">{log.entityId?.slice(0, 8) || '—'}</span></td>
                    <td className="truncate">{log.details || '—'}</td>
                    <td className="mono">{log.ipAddress || '—'}</td>
                    <td>{dateTime(log.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {items && items.length === 0 && <div className="empty-inline">No audit entries found.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>
    </div>
  )
}
