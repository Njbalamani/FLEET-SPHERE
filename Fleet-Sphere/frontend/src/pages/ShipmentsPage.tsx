import { useEffect, useState } from 'react'
import { Boxes, MapPinned, PackageCheck, Plus, Search, Truck } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Customer, PagedResponse, Shipment, Trip } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime, number, toIso } from '../lib/format'
import { useAuth } from '../context/AuthContext'

const statuses = ['REGISTERED', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'DELAYED', 'CANCELLED']

export function ShipmentsPage() {
  const { user } = useAuth()
  const canPlan = ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER'].includes(user?.role || '')
  const canMove = canPlan || user?.role === 'DRIVER'
  const [page, setPage] = useState<PagedResponse<Shipment> | null>(null)
  const [customers, setCustomers] = useState<Customer[]>([])
  const [trips, setTrips] = useState<Trip[]>([])
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [assignShipment, setAssignShipment] = useState<Shipment | null>(null)
  const [deliverShipment, setDeliverShipment] = useState<Shipment | null>(null)
  const [trackNo, setTrackNo] = useState('')
  const [tracked, setTracked] = useState<Shipment | null>(null)
  const [tripId, setTripId] = useState('')
  const [deliverForm, setDeliverForm] = useState({ recipientName: '', confirmationCode: '', notes: '' })
  const [form, setForm] = useState({ customerId: '', origin: '', destination: '', weightKg: '', scheduledDelivery: '', notes: '' })

  const load = async () => {
    setLoading(true)
    try {
      const [shipmentPage, customerPage, tripPage] = await Promise.all([
        api.get<PagedResponse<Shipment>>('/api/shipments', { params: { page: pageNumber, size: 10, sort: 'createdAt,desc', status: status || undefined, search: search || undefined } }),
        api.get<PagedResponse<Customer>>('/api/customers', { params: { size: 100 } }),
        api.get<PagedResponse<Trip>>('/api/trips', { params: { size: 100 } }),
      ])
      setPage(shipmentPage.data)
      setCustomers(customerPage.data.content)
      setTrips(tripPage.data.content)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, status, search])

  const create = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/shipments', {
        ...form,
        weightKg: form.weightKg ? Number(form.weightKg) : undefined,
        scheduledDelivery: toIso(form.scheduledDelivery),
      })
      setCreateOpen(false)
      setForm({ customerId: '', origin: '', destination: '', weightKg: '', scheduledDelivery: '', notes: '' })
      setNotice('Shipment registered')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const assign = async () => {
    if (!assignShipment || !tripId) return
    try {
      await api.post(`/api/shipments/${assignShipment.id}/assign`, { tripId })
      setAssignShipment(null)
      setNotice('Shipment assigned to trip')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const updateStatus = async (shipment: Shipment, next: string) => {
    try {
      await api.patch(`/api/shipments/${shipment.id}/status`, { status: next })
      setNotice(`Shipment marked ${next.toLowerCase().replaceAll('_', ' ')}`)
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const deliver = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!deliverShipment) return
    try {
      await api.post(`/api/shipments/${deliverShipment.id}/deliver`, deliverForm)
      setDeliverShipment(null)
      setDeliverForm({ recipientName: '', confirmationCode: '', notes: '' })
      setNotice('Delivery confirmed, invoice generated')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const track = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      const response = await api.get<Shipment>(`/api/shipments/track/${encodeURIComponent(trackNo)}`)
      setTracked(response.data)
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <div className="stack">
      <PageHeader
        title="Shipment tracking"
        subtitle="Customer deliveries, trip linkage, status milestones and proof of delivery."
        actions={canPlan && <button className="primary" onClick={() => setCreateOpen(true)}><Plus size={16} /> New shipment</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="card track-card">
        <div><span className="track-icon"><MapPinned size={22} /></span><div><h2>Track a shipment</h2><p>Enter a tracking number to retrieve live status.</p></div></div>
        <form onSubmit={track}>
          <input required placeholder="e.g. FS-2026-0001" value={trackNo} onChange={(e) => setTrackNo(e.target.value)} />
          <button className="primary" type="submit">Track</button>
        </form>
        {tracked && (
          <div className="track-result">
            <div><strong>{tracked.trackingNumber}</strong><span>{tracked.origin} → {tracked.destination}</span></div>
            <Badge value={tracked.status} />
            <span>Expected {dateTime(tracked.scheduledDelivery)}</span>
            <span>{tracked.tripNumber || 'No trip assigned'}</span>
          </div>
        )}
      </div>

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Search tracking number, customer or destination" value={search} onChange={(e) => { setSearch(e.target.value); setPageNumber(0) }} /></div>
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPageNumber(0) }}>
          <option value="">All statuses</option>
          {statuses.map((s) => <option key={s}>{s}</option>)}
        </select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Shipment</th><th>Customer</th><th>Route</th><th>Weight</th><th>Delivery</th><th>Trip</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {page?.content.map((shipment) => (
                  <tr key={shipment.id}>
                    <td><div className="entity"><span className="entity-icon mint"><Boxes size={16} /></span><div><strong className="mono">{shipment.trackingNumber}</strong><span>{shipment.origin}</span></div></div></td>
                    <td>{shipment.customerName}</td>
                    <td>{shipment.destination}</td>
                    <td>{shipment.weightKg ? `${number(shipment.weightKg, 1)} kg` : '—'}</td>
                    <td><span>{dateTime(shipment.scheduledDelivery)}</span><span className="sub">{shipment.deliveredAt ? `Delivered ${dateTime(shipment.deliveredAt)}` : 'Pending'}</span></td>
                    <td>{shipment.tripNumber || '—'}</td>
                    <td><Badge value={shipment.status} /></td>
                    <td>
                      <div className="row-actions">
                        {canPlan && !shipment.tripId && <button className="ghost small" onClick={() => { setAssignShipment(shipment); setTripId('') }}><Truck size={14} /> Assign</button>}
                        {canMove && shipment.status === 'REGISTERED' && <button className="ghost small" onClick={() => updateStatus(shipment, 'PICKED_UP')}>Pick up</button>}
                        {canMove && shipment.status === 'PICKED_UP' && <button className="ghost small" onClick={() => updateStatus(shipment, 'IN_TRANSIT')}>In transit</button>}
                        {canMove && shipment.status === 'IN_TRANSIT' && <button className="ghost small" onClick={() => updateStatus(shipment, 'OUT_FOR_DELIVERY')}>Out for delivery</button>}
                        {canMove && shipment.status === 'OUT_FOR_DELIVERY' && <button className="ghost small" onClick={() => setDeliverShipment(shipment)}><PackageCheck size={14} /> Deliver</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {page && page.content.length === 0 && <div className="empty-inline">No shipments match the current filters.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={createOpen} title="Register shipment" onClose={() => setCreateOpen(false)} width="720px">
        <form className="form-grid" onSubmit={create}>
          <Field label="Customer"><select required value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })}><option value="">Select customer</option>{customers.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
          <Field label="Origin"><input required value={form.origin} onChange={(e) => setForm({ ...form, origin: e.target.value })} /></Field>
          <Field label="Destination"><input required value={form.destination} onChange={(e) => setForm({ ...form, destination: e.target.value })} /></Field>
          <Field label="Weight (kg)"><input type="number" step="0.1" min="0" value={form.weightKg} onChange={(e) => setForm({ ...form, weightKg: e.target.value })} /></Field>
          <Field label="Scheduled delivery"><input type="datetime-local" required value={form.scheduledDelivery} onChange={(e) => setForm({ ...form, scheduledDelivery: e.target.value })} /></Field>
          <Field label="Notes"><input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCreateOpen(false)}>Cancel</button><button className="primary" type="submit">Register shipment</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(assignShipment)} title={`Assign trip · ${assignShipment?.trackingNumber || ''}`} onClose={() => setAssignShipment(null)}>
        <div className="stack-sm">
          <Field label="Trip"><select value={tripId} onChange={(e) => setTripId(e.target.value)}><option value="">Select trip</option>{trips.map((t) => <option key={t.id} value={t.id}>{t.tripNumber} · {t.pickupLocation} → {t.destinationLocation}</option>)}</select></Field>
          <button className="primary full" disabled={!tripId} onClick={assign}>Assign shipment</button>
        </div>
      </Modal>

      <Modal open={Boolean(deliverShipment)} title={`Confirm delivery · ${deliverShipment?.trackingNumber || ''}`} onClose={() => setDeliverShipment(null)}>
        <form className="stack-sm" onSubmit={deliver}>
          <Field label="Recipient name"><input required value={deliverForm.recipientName} onChange={(e) => setDeliverForm({ ...deliverForm, recipientName: e.target.value })} /></Field>
          <Field label="Confirmation code"><input value={deliverForm.confirmationCode} onChange={(e) => setDeliverForm({ ...deliverForm, confirmationCode: e.target.value })} /></Field>
          <Field label="Notes"><textarea rows={2} value={deliverForm.notes} onChange={(e) => setDeliverForm({ ...deliverForm, notes: e.target.value })} /></Field>
          <button className="primary full" type="submit">Confirm delivery</button>
        </form>
      </Modal>
    </div>
  )
}
