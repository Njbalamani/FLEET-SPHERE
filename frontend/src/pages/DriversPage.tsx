import { useEffect, useState } from 'react'
import { BadgeCheck, History, Plus, Search, ShieldAlert, UserRound } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Driver, PagedResponse, User } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateOnly } from '../lib/format'
import { useAuth } from '../context/AuthContext'

export function DriversPage() {
  const { user } = useAuth()
  const canManage = user?.role === 'SUPER_ADMIN' || user?.role === 'FLEET_MANAGER' || user?.role === 'OPERATIONS_MANAGER'
  const [page, setPage] = useState<PagedResponse<Driver> | null>(null)
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [verification, setVerification] = useState('')
  const [available, setAvailable] = useState('')
  const [pageNumber, setPageNumber] = useState(0)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [users, setUsers] = useState<User[]>([])
  const [form, setForm] = useState({ userId: '', licenseNumber: '', licenseIssuer: '', licenseExpiry: '', hireDate: '', notes: '' })
  const [verifyDriver, setVerifyDriver] = useState<Driver | null>(null)
  const [verifyStatus, setVerifyStatus] = useState<'VERIFIED' | 'REJECTED'>('VERIFIED')
  const [verifyNotes, setVerifyNotes] = useState('')
  const [historyDriver, setHistoryDriver] = useState<Driver | null>(null)
  const [history, setHistory] = useState<Array<Record<string, unknown>>>([])

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<Driver>>('/api/drivers', {
        params: {
          page: pageNumber, size: 10, sort: 'createdAt,desc',
          search: search || undefined, status: status || undefined,
          verification: verification || undefined, available: available || undefined,
        },
      })
      setPage(response.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, search, status, verification, available])

  const openCreate = async () => {
    setCreateOpen(true)
    try {
      const response = await api.get<PagedResponse<User>>('/api/users', { params: { role: 'DRIVER', active: true, size: 100 } })
      setUsers(response.data.content)
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const register = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/drivers', form)
      setCreateOpen(false)
      setForm({ userId: '', licenseNumber: '', licenseIssuer: '', licenseExpiry: '', hireDate: '', notes: '' })
      setNotice('Driver profile created')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const verify = async () => {
    if (!verifyDriver) return
    try {
      await api.post(`/api/drivers/${verifyDriver.id}/verify`, { verificationStatus: verifyStatus, notes: verifyNotes })
      setVerifyDriver(null)
      setNotice(`Driver ${verifyStatus.toLowerCase()}`)
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const changeStatus = async (driver: Driver, next: string) => {
    try {
      await api.patch(`/api/drivers/${driver.id}/status`, { status: next })
      setNotice('Driver status updated')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openHistory = async (driver: Driver) => {
    setHistoryDriver(driver)
    try {
      const response = await api.get(`/api/drivers/${driver.id}/history`)
      setHistory(response.data)
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <div className="stack">
      <PageHeader
        title="Driver management"
        subtitle="Licence verification, availability, performance and trip history."
        actions={canManage && <button className="primary" onClick={openCreate}><Plus size={16} /> Register driver</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Search name, email or licence" value={search} onChange={(e) => { setSearch(e.target.value); setPageNumber(0) }} /></div>
        <select value={verification} onChange={(e) => { setVerification(e.target.value); setPageNumber(0) }}>
          <option value="">All verification</option><option>PENDING</option><option>VERIFIED</option><option>REJECTED</option>
        </select>
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPageNumber(0) }}>
          <option value="">All statuses</option><option>ACTIVE</option><option>SUSPENDED</option><option>INACTIVE</option>
        </select>
        <select value={available} onChange={(e) => { setAvailable(e.target.value); setPageNumber(0) }}>
          <option value="">Any availability</option><option value="true">Available</option><option value="false">Unavailable</option>
        </select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Driver</th><th>Licence</th><th>Verification</th><th>Status</th><th>Performance</th><th>Trips</th><th>Actions</th></tr></thead>
              <tbody>
                {page?.content.map((driver) => (
                  <tr key={driver.id}>
                    <td><div className="entity"><span className="entity-icon round"><UserRound size={16} /></span><div><strong>{driver.fullName}</strong><span>{driver.email}</span></div></div></td>
                    <td><strong className="mono">{driver.licenseNumber}</strong><span className="sub">Expires {dateOnly(driver.licenseExpiry)}</span></td>
                    <td><Badge value={driver.verificationStatus} /></td>
                    <td><Badge value={driver.available ? 'AVAILABLE' : driver.status} /></td>
                    <td>
                      <div className="score"><div className="score-bar"><i style={{ width: `${driver.performanceScore}%` }} /></div><span>{driver.performanceScore}%</span></div>
                    </td>
                    <td>{driver.totalTrips}<span className="sub">{driver.onTimeDeliveries} on time</span></td>
                    <td>
                      <div className="row-actions">
                        {canManage && driver.verificationStatus === 'PENDING' && <button className="ghost small" onClick={() => { setVerifyDriver(driver); setVerifyStatus('VERIFIED'); setVerifyNotes('') }}><BadgeCheck size={14} /> Verify</button>}
                        {canManage && driver.verificationStatus === 'VERIFIED' && driver.status === 'ACTIVE' && <button className="ghost small" onClick={() => changeStatus(driver, 'SUSPENDED')}><ShieldAlert size={14} /> Suspend</button>}
                        {canManage && driver.status === 'SUSPENDED' && <button className="ghost small" onClick={() => changeStatus(driver, 'ACTIVE')}>Reactivate</button>}
                        <button className="icon-ghost" title="Trip history" onClick={() => openHistory(driver)}><History size={15} /></button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {page && page.content.length === 0 && <div className="empty-inline">No drivers match the current filters.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={createOpen} title="Register driver profile" onClose={() => setCreateOpen(false)} width="700px">
        <form className="form-grid" onSubmit={register}>
          <Field label="Driver user account" hint="Create the user account first under Users & roles.">
            <select required value={form.userId} onChange={(e) => setForm({ ...form, userId: e.target.value })}>
              <option value="">Select user</option>
              {users.map((u) => <option key={u.id} value={u.id}>{u.fullName} · {u.email}</option>)}
            </select>
          </Field>
          <Field label="Licence number"><input required value={form.licenseNumber} onChange={(e) => setForm({ ...form, licenseNumber: e.target.value })} /></Field>
          <Field label="Licence issuer"><input value={form.licenseIssuer} onChange={(e) => setForm({ ...form, licenseIssuer: e.target.value })} /></Field>
          <Field label="Licence expiry"><input type="date" required value={form.licenseExpiry} onChange={(e) => setForm({ ...form, licenseExpiry: e.target.value })} /></Field>
          <Field label="Hire date"><input type="date" value={form.hireDate} onChange={(e) => setForm({ ...form, hireDate: e.target.value })} /></Field>
          <Field label="Notes"><input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCreateOpen(false)}>Cancel</button><button className="primary" type="submit">Create profile</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(verifyDriver)} title={`Verify ${verifyDriver?.fullName || ''}`} onClose={() => setVerifyDriver(null)}>
        <div className="stack-sm">
          <Field label="Verification decision"><select value={verifyStatus} onChange={(e) => setVerifyStatus(e.target.value as 'VERIFIED' | 'REJECTED')}><option>VERIFIED</option><option>REJECTED</option></select></Field>
          <Field label="Notes"><textarea rows={3} value={verifyNotes} onChange={(e) => setVerifyNotes(e.target.value)} /></Field>
          <button className="primary full" onClick={verify}>Submit decision</button>
        </div>
      </Modal>

      <Modal open={Boolean(historyDriver)} title={`Trip history · ${historyDriver?.fullName || ''}`} onClose={() => setHistoryDriver(null)} width="720px">
        <div className="list">
          {history.map((item, index) => (
            <div className="list-row" key={String(item.id || index)}>
              <div className="list-icon"><History size={16} /></div>
              <div className="grow"><strong>{String(item.tripNumber || 'Trip')}</strong><span>{String(item.pickupLocation || item.origin || '')} → {String(item.destinationLocation || item.destination || '')}</span></div>
              <Badge value={String(item.status || '')} />
            </div>
          ))}
          {history.length === 0 && <p className="muted">No trip history recorded.</p>}
        </div>
      </Modal>
    </div>
  )
}
