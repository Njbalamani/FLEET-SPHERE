import { useEffect, useState } from 'react'
import { AlertTriangle, Bell, CheckCheck, Info, ShieldAlert } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { NotificationItem, PagedResponse } from '../types'
import { PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime, classNames } from '../lib/format'

export function NotificationsPage() {
  const [page, setPage] = useState<PagedResponse<NotificationItem> | null>(null)
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [onlyUnread, setOnlyUnread] = useState(false)
  const [error, setError] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<NotificationItem>>('/api/notifications', { params: { page: pageNumber, size: 12, sort: 'createdAt,desc' } })
      setPage(response.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber])

  const markRead = async (item: NotificationItem) => {
    if (item.read) return
    try {
      await api.patch(`/api/notifications/${item.id}/read`)
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const markAll = async () => {
    try {
      await api.patch('/api/notifications/read-all')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const icon = (severity: string) => severity === 'CRITICAL' ? <ShieldAlert /> : severity === 'WARNING' ? <AlertTriangle /> : <Info />
  const items = page?.content.filter((item) => !onlyUnread || !item.read) || []
  const unread = page?.content.filter((item) => !item.read).length || 0

  return (
    <div className="stack">
      <PageHeader
        title="Notification center"
        subtitle="Operational alerts for maintenance, fuel, shipments, finance and dispatch."
        actions={<button className="secondary" onClick={markAll}><CheckCheck size={16} /> Mark all read</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}

      <div className="toolbar">
        <div className="segmented">
          <button className={!onlyUnread ? 'active' : ''} onClick={() => setOnlyUnread(false)}>All</button>
          <button className={onlyUnread ? 'active' : ''} onClick={() => setOnlyUnread(true)}>Unread {unread > 0 && `(${unread})`}</button>
        </div>
      </div>

      <div className="card notification-list">
        {loading ? <Spinner /> : (
          <>
            {items.map((item) => (
              <button key={item.id} className={classNames('notification-row', !item.read && 'unread', item.severity.toLowerCase())} onClick={() => markRead(item)}>
                <span className="notification-icon">{icon(item.severity)}</span>
                <div className="grow">
                  <strong>{item.title}</strong>
                  <p>{item.message}</p>
                  <span>{item.type.replaceAll('_', ' ')} · {dateTime(item.createdAt)}</span>
                </div>
                {!item.read && <span className="unread-dot" />}
              </button>
            ))}
            {items.length === 0 && <div className="empty-inline"><Bell size={18} /> Nothing here. You are all caught up.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>
    </div>
  )
}
