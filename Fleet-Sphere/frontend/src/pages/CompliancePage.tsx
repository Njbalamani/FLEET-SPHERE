import { useEffect, useMemo, useState } from 'react'
import { AlertTriangle, CalendarClock, ShieldCheck, ShieldAlert } from 'lucide-react'
import { Link } from 'react-router-dom'
import { api, errorMessage } from '../lib/api'
import type { ComplianceItem } from '../types'
import { Badge, PageHeader, Spinner, StatCard } from '../components/ui'
import { classNames, dateOnly } from '../lib/format'

const windows = [30, 60, 90, 365]

function remainingLabel(days: number) {
  if (days < 0) return `Expired ${Math.abs(days)} day${Math.abs(days) === 1 ? '' : 's'} ago`
  if (days === 0) return 'Expires today'
  return `${days} day${days === 1 ? '' : 's'} left`
}

export function CompliancePage() {
  const [days, setDays] = useState(30)
  const [items, setItems] = useState<ComplianceItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const load = async () => {
      setLoading(true)
      try {
        const response = await api.get<ComplianceItem[]>('/api/compliance/expiring', { params: { days, limit: 200 } })
        setItems(response.data)
        setError('')
      } catch (err) {
        setError(errorMessage(err))
      } finally {
        setLoading(false)
      }
    }
    void load()
  }, [days])

  const counts = useMemo(() => ({
    critical: items.filter((item) => item.severity === 'CRITICAL').length,
    warning: items.filter((item) => item.severity === 'WARNING').length,
    vehicles: items.filter((item) => item.type.startsWith('VEHICLE_')).length,
    drivers: items.filter((item) => item.type === 'DRIVER_LICENSE').length,
  }), [items])

  return (
    <div className="stack">
      <PageHeader
        title="Compliance watch"
        subtitle="Monitor vehicle registration, insurance and driver licence expiries before they disrupt operations."
        actions={
          <>
            <Link className="secondary" to="/vehicles">Vehicles</Link>
            <Link className="secondary" to="/drivers">Drivers</Link>
          </>
        }
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}

      <section className="stats-grid compliance-stats">
        <StatCard label="Critical expiries" value={String(counts.critical)} hint="Due within 7 days" icon={<ShieldAlert />} tone="rose" />
        <StatCard label="Warnings" value={String(counts.warning)} hint="Due within 30 days" icon={<AlertTriangle />} tone="amber" />
        <StatCard label="Vehicle documents" value={String(counts.vehicles)} hint="Registration and insurance" icon={<CalendarClock />} tone="indigo" />
        <StatCard label="Driver licences" value={String(counts.drivers)} hint="Active drivers requiring renewal" icon={<ShieldCheck />} tone="emerald" />
      </section>

      <div className="toolbar">
        <div className="segmented">
          {windows.map((value) => (
            <button key={value} className={days === value ? 'active' : ''} onClick={() => setDays(value)}>
              {value === 365 ? '1 year' : `${value} days`}
            </button>
          ))}
        </div>
        <span className="muted">{items.length} item{items.length === 1 ? '' : 's'} in the selected window</span>
      </div>

      <div className="card table-card">
        {loading ? <Spinner label="Checking compliance dates" /> : (
          <>
            <table>
              <thead>
                <tr><th>Severity</th><th>Document</th><th>Reference</th><th>Expiry date</th><th>Countdown</th></tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={`${item.type}-${item.entityId}`}>
                    <td><Badge value={item.severity} /></td>
                    <td>
                      <div className="entity">
                        <span className={classNames('entity-icon', item.severity === 'CRITICAL' && 'danger')}>
                          {item.type === 'DRIVER_LICENSE' ? <ShieldCheck size={17} /> : <CalendarClock size={17} />}
                        </span>
                        <div>
                          <strong>{item.type.replaceAll('_', ' ')}</strong>
                          <span>{item.subject}</span>
                        </div>
                      </div>
                    </td>
                    <td className="mono">{item.reference}</td>
                    <td>{dateOnly(item.expiryDate)}</td>
                    <td className={classNames('countdown', item.severity.toLowerCase())}>{remainingLabel(item.daysRemaining)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            {items.length === 0 && <div className="empty-inline">No expiring documents in this window.</div>}
          </>
        )}
      </div>
    </div>
  )
}
