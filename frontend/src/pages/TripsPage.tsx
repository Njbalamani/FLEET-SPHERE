import { useEffect, useState } from 'react'
import { CheckCircle2, MapPin, Play, Plus, Search, Truck, UserRound, XCircle } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Driver, PagedResponse, Route, Trip, Vehicle } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime, number, toIso } from '../lib/format'
import { useAuth } from '../context/AuthContext'

const statuses = ['REQUESTED', 'APPROVED', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED']

export function TripsPage() {
  const { user } = useAuth()
  const canPlan = user?.role === 'SUPER_ADMIN' || user?.role === 'FLEET_MANAGER' || user?.role === 'OPERATIONS_MANAGER'
  const canDrive = canPlan || user?.role === 'DRIVER'
  const [page, setPage] = useState<PagedResponse<Trip> | null>(null)
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [pageNumber, setPageNumber] = useState(0)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [assignTrip, setAssignTrip] = useState<Trip | null>(null)
  const [completeTrip, setCompleteTrip] = useState<Trip | null>(null)
  const [cancelTrip, setCancelTrip] = useState<Trip | null>(null)
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [drivers, setDrivers] = useState<Driver[]>([])
  const [routes, setRoutes] = useState<Route[]>([])
  const [assignForm, setAssignForm] = useState({ vehicleId: '', driverId: '' })
  const [completeForm, setCompleteForm] = useState({ actualOdometerKm: '', notes: '' })
  const [cancelReason, setCancelReason] = useState('')
  const [form, setForm] = useState({
    title: '', pickupLocation: '', destinationLocation: '', scheduledDeparture: '',
    scheduledArrival: '', distanceKm: '', routeId: '', cargoDescription: '',
  })

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<Trip>>('/api/trips', {
        params: { page: pageNumber, size: 10, sort: 'createdAt,desc', status: status || undefined },
      })
      setPage(response.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, status])

  const openCreate = async () => {
    setCreateOpen(true)
    const response = await api.get<PagedResponse<Route>>('/api/routes', { params: { size: 100 } })
    setRoutes(response.data.content)
  }

  const create = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/trips', {
        ...form,
        distanceKm: form.distanceKm ? Number(form.distanceKm) : undefined,
        routeId: form.routeId || undefined,
        scheduledDeparture: toIso(form.scheduledDeparture),
        scheduledArrival: toIso(form.scheduledArrival),
      })
      setCreateOpen(false)
      setNotice('Trip request created')
      setForm({ title: '', pickupLocation: '', destinationLocation: '', scheduledDeparture: '', scheduledArrival: '', distanceKm: '', routeId: '', cargoDescription: '' })
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openAssign = async (trip: Trip) => {
    setAssignTrip(trip)
    setAssignForm({ vehicleId: '', driverId: '' })
    const [vehiclePage, driverPage] = await Promise.all([
      api.get<PagedResponse<Vehicle>>('/api/vehicles', { params: { size: 100, status: 'AVAILABLE' } }),
      api.get<PagedResponse<Driver>>('/api/drivers', { params: { size: 100, available: true, verification: 'VERIFIED', status: 'ACTIVE' } }),
    ])
    setVehicles(vehiclePage.data.content)
    setDrivers(driverPage.data.content)
  }

  const assign = async () => {
    if (!assignTrip) return
    try {
      await api.post(`/api/trips/${assignTrip.id}/assign`, assignForm)
      setAssignTrip(null)
      setNotice('Trip assigned to vehicle and driver')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const simpleAction = async (trip: Trip, action: string, label: string) => {
    try {
      await api.post(`/api/trips/${trip.id}/${action}`)
      setNotice(label)
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const complete = async () => {
    if (!completeTrip) return
    try {
      await api.post(`/api/trips/${completeTrip.id}/complete`, {
        actualOdometerKm: completeForm.actualOdometerKm ? Number(completeForm.actualOdometerKm) : undefined,
        notes: completeForm.notes || undefined,
      })
      setCompleteTrip(null)
      setCompleteForm({ actualOdometerKm: '', notes: '' })
      setNotice('Trip completed and vehicle released')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const cancel = async () => {
    if (!cancelTrip || !cancelReason.trim()) return
    try {
      await api.post(`/api/trips/${cancelTrip.id}/cancel`, { reason: cancelReason })
      setCancelTrip(null)
      setCancelReason('')
      setNotice('Trip cancelled')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const visible = page?.content.filter((trip) => !search || `${trip.tripNumber} ${trip.title} ${trip.pickupLocation} ${trip.destinationLocation}`.toLowerCase().includes(search.toLowerCase()))

  return (
    <div className="stack">
      <PageHeader
        title="Trip dispatch"
        subtitle="Request, approve, assign, execute and close trips with vehicle and driver conflict checks."
        actions={canPlan && <button className="primary" onClick={openCreate}><Plus size={16} /> New trip</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Filter visible trips" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPageNumber(0) }}>
          <option value="">All statuses</option>
          {statuses.map((s) => <option key={s}>{s}</option>)}
        </select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Trip</th><th>Route</th><th>Schedule</th><th>Assignment</th><th>Distance</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {visible?.map((trip) => (
                  <tr key={trip.id}>
                    <td><strong>{trip.tripNumber}</strong><span className="sub">{trip.title}</span></td>
                    <td><div className="entity"><span className="entity-icon"><MapPin size={15} /></span><div><strong>{trip.pickupLocation}</strong><span>{trip.destinationLocation}</span></div></div></td>
                    <td><span>{dateTime(trip.scheduledDeparture)}</span><span className="sub">Arrive {dateTime(trip.scheduledArrival)}</span></td>
                    <td><span>{trip.vehicleRegistration || 'Unassigned'}</span><span className="sub">{trip.driverName || 'No driver'}</span></td>
                    <td>{trip.distanceKm ? `${number(trip.distanceKm, 1)} km` : '—'}</td>
                    <td><Badge value={trip.status} /></td>
                    <td>
                      <div className="row-actions">
                        {canPlan && trip.status === 'REQUESTED' && <button className="ghost small" onClick={() => simpleAction(trip, 'approve', 'Trip approved')}><CheckCircle2 size={14} /> Approve</button>}
                        {canPlan && trip.status === 'APPROVED' && <button className="ghost small" onClick={() => openAssign(trip)}><Truck size={14} /> Assign</button>}
                        {canDrive && trip.status === 'ASSIGNED' && <button className="ghost small" onClick={() => simpleAction(trip, 'start', 'Trip started')}><Play size={14} /> Start</button>}
                        {canDrive && trip.status === 'IN_PROGRESS' && <button className="ghost small" onClick={() => setCompleteTrip(trip)}><CheckCircle2 size={14} /> Complete</button>}
                        {canPlan && (trip.status === 'REQUESTED' || trip.status === 'APPROVED' || trip.status === 'ASSIGNED') && <button className="icon-ghost danger" title="Cancel trip" onClick={() => setCancelTrip(trip)}><XCircle size={15} /></button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {visible && visible.length === 0 && <div className="empty-inline">No trips match the current filters.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={createOpen} title="Create trip request" onClose={() => setCreateOpen(false)} width="760px">
        <form className="form-grid" onSubmit={create}>
          <Field label="Trip title"><input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} /></Field>
          <Field label="Pickup location"><input required value={form.pickupLocation} onChange={(e) => setForm({ ...form, pickupLocation: e.target.value })} /></Field>
          <Field label="Destination"><input required value={form.destinationLocation} onChange={(e) => setForm({ ...form, destinationLocation: e.target.value })} /></Field>
          <Field label="Route blueprint"><select value={form.routeId} onChange={(e) => {
            const route = routes.find((r) => r.id === e.target.value)
            setForm({ ...form, routeId: e.target.value, distanceKm: route ? String(route.distanceKm) : form.distanceKm })
          }}><option value="">Custom route</option>{routes.map((r) => <option key={r.id} value={r.id}>{r.routeNumber} · {r.name}</option>)}</select></Field>
          <Field label="Scheduled departure"><input type="datetime-local" required value={form.scheduledDeparture} onChange={(e) => setForm({ ...form, scheduledDeparture: e.target.value })} /></Field>
          <Field label="Scheduled arrival"><input type="datetime-local" required value={form.scheduledArrival} onChange={(e) => setForm({ ...form, scheduledArrival: e.target.value })} /></Field>
          <Field label="Distance (km)"><input type="number" min="0" value={form.distanceKm} onChange={(e) => setForm({ ...form, distanceKm: e.target.value })} /></Field>
          <Field label="Cargo description"><input value={form.cargoDescription} onChange={(e) => setForm({ ...form, cargoDescription: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCreateOpen(false)}>Cancel</button><button className="primary" type="submit">Submit trip request</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(assignTrip)} title={`Assign resources · ${assignTrip?.tripNumber || ''}`} onClose={() => setAssignTrip(null)}>
        <div className="stack-sm">
          <Field label="Available vehicle"><select value={assignForm.vehicleId} onChange={(e) => setAssignForm({ ...assignForm, vehicleId: e.target.value })}><option value="">Select vehicle</option>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber} · {v.make} {v.model}</option>)}</select></Field>
          <Field label="Verified available driver"><select value={assignForm.driverId} onChange={(e) => setAssignForm({ ...assignForm, driverId: e.target.value })}><option value="">Select driver</option>{drivers.map((d) => <option key={d.id} value={d.id}>{d.fullName} · {d.performanceScore}%</option>)}</select></Field>
          <div className="alert info"><Truck size={16} /> Assignment checks driver availability, vehicle status and licence validity before dispatch.</div>
          <button className="primary full" disabled={!assignForm.vehicleId || !assignForm.driverId} onClick={assign}>Confirm dispatch</button>
        </div>
      </Modal>

      <Modal open={Boolean(completeTrip)} title={`Complete ${completeTrip?.tripNumber || ''}`} onClose={() => setCompleteTrip(null)}>
        <div className="stack-sm">
          <Field label="Actual odometer (km)"><input type="number" min="0" value={completeForm.actualOdometerKm} onChange={(e) => setCompleteForm({ ...completeForm, actualOdometerKm: e.target.value })} /></Field>
          <Field label="Completion notes"><textarea rows={3} value={completeForm.notes} onChange={(e) => setCompleteForm({ ...completeForm, notes: e.target.value })} /></Field>
          <button className="primary full" onClick={complete}>Complete trip</button>
        </div>
      </Modal>

      <Modal open={Boolean(cancelTrip)} title={`Cancel ${cancelTrip?.tripNumber || ''}`} onClose={() => setCancelTrip(null)}>
        <div className="stack-sm">
          <Field label="Cancellation reason"><textarea rows={3} required value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} /></Field>
          <button className="danger full" disabled={!cancelReason.trim()} onClick={cancel}>Cancel trip</button>
        </div>
      </Modal>

      <div className="hint-row"><UserRound size={15} /> Role-aware actions: planners approve and assign, drivers start and complete.</div>
    </div>
  )
}
