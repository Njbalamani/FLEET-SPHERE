import { useEffect, useState } from 'react'
import { Plus, Search, Truck, Upload, UserRoundCheck } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Driver, PagedResponse, Vehicle, VehicleCategory, VehicleStatus } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateOnly, number, toIso } from '../lib/format'
import { useAuth } from '../context/AuthContext'

const categories: VehicleCategory[] = ['SEDAN', 'SUV', 'VAN', 'TRUCK', 'BUS', 'MOTORCYCLE', 'REFRIGERATED', 'HEAVY_EQUIPMENT', 'OTHER']
const statuses: VehicleStatus[] = ['AVAILABLE', 'ASSIGNED', 'IN_SERVICE', 'OUT_OF_SERVICE', 'INACTIVE']

const emptyVehicle = {
  vin: '', registrationNumber: '', make: '', model: '', modelYear: new Date().getFullYear(),
  category: 'TRUCK' as VehicleCategory, registrationExpiry: '', insuranceProvider: '',
  insurancePolicyNumber: '', insuranceExpiry: '', color: '', notes: '',
}

export function VehiclesPage() {
  const { user } = useAuth()
  const canManage = user?.role === 'SUPER_ADMIN' || user?.role === 'FLEET_MANAGER'
  const canOperate = canManage || user?.role === 'OPERATIONS_MANAGER'
  const [page, setPage] = useState<PagedResponse<Vehicle> | null>(null)
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [category, setCategory] = useState('')
  const [pageNumber, setPageNumber] = useState(0)
  const [createOpen, setCreateOpen] = useState(false)
  const [form, setForm] = useState(emptyVehicle)
  const [assignVehicle, setAssignVehicle] = useState<Vehicle | null>(null)
  const [drivers, setDrivers] = useState<Driver[]>([])
  const [driverId, setDriverId] = useState('')
  const [docVehicle, setDocVehicle] = useState<Vehicle | null>(null)
  const [documentType, setDocumentType] = useState('REGISTRATION')
  const [file, setFile] = useState<File | null>(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<Vehicle>>('/api/vehicles', {
        params: { page: pageNumber, size: 10, sort: 'createdAt,desc', search: search || undefined, status: status || undefined, category: category || undefined },
      })
      setPage(response.data)
      setError('')
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, search, status, category])

  const createVehicle = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/vehicles', {
        ...form,
        registrationExpiry: toIso(form.registrationExpiry),
        insuranceExpiry: toIso(form.insuranceExpiry),
      })
      setCreateOpen(false)
      setForm(emptyVehicle)
      setNotice('Vehicle registered successfully')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openAssign = async (vehicle: Vehicle) => {
    setAssignVehicle(vehicle)
    setDriverId('')
    const response = await api.get<PagedResponse<Driver>>('/api/drivers', { params: { size: 100, available: true, verification: 'VERIFIED' } })
    setDrivers(response.data.content)
  }

  const assign = async () => {
    if (!assignVehicle || !driverId) return
    try {
      await api.post(`/api/vehicles/${assignVehicle.id}/assign`, { driverId })
      setAssignVehicle(null)
      setNotice('Driver assigned to vehicle')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const changeStatus = async (vehicle: Vehicle, next: VehicleStatus) => {
    try {
      await api.patch(`/api/vehicles/${vehicle.id}/status`, { status: next })
      setNotice(`Vehicle marked ${next.replaceAll('_', ' ').toLowerCase()}`)
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const release = async (vehicle: Vehicle) => {
    try {
      await api.post(`/api/vehicles/${vehicle.id}/release`)
      setNotice('Vehicle released')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const uploadDoc = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!docVehicle || !file) return
    const body = new FormData()
    body.append('documentType', documentType)
    body.append('file', file)
    try {
      await api.post(`/api/vehicles/${docVehicle.id}/documents`, body, { headers: { 'Content-Type': 'multipart/form-data' } })
      setDocVehicle(null)
      setFile(null)
      setNotice('Document stored securely')
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <div className="stack">
      <PageHeader
        title="Vehicle management"
        subtitle="Registration, lifecycle, driver assignment, compliance documents and availability."
        actions={canManage && <button className="primary" onClick={() => setCreateOpen(true)}><Plus size={16} /> Register vehicle</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Search VIN, registration, make or model" value={search} onChange={(e) => { setSearch(e.target.value); setPageNumber(0) }} /></div>
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPageNumber(0) }}>
          <option value="">All statuses</option>
          {statuses.map((s) => <option key={s}>{s}</option>)}
        </select>
        <select value={category} onChange={(e) => { setCategory(e.target.value); setPageNumber(0) }}>
          <option value="">All categories</option>
          {categories.map((c) => <option key={c}>{c}</option>)}
        </select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Vehicle</th><th>VIN / Registration</th><th>Category</th><th>Odometer</th><th>Insurance</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {page?.content.map((vehicle) => (
                  <tr key={vehicle.id}>
                    <td><div className="entity"><span className="entity-icon"><Truck size={17} /></span><div><strong>{vehicle.make} {vehicle.model}</strong><span>{vehicle.modelYear} · {vehicle.color || 'No color'}</span></div></div></td>
                    <td><strong className="mono">{vehicle.registrationNumber}</strong><span className="sub">{vehicle.vin}</span></td>
                    <td>{vehicle.category.replaceAll('_', ' ')}</td>
                    <td>{number(vehicle.odometerKm)} km</td>
                    <td><span>{vehicle.insuranceProvider || '—'}</span><span className="sub">Expires {dateOnly(vehicle.insuranceExpiry)}</span></td>
                    <td><Badge value={vehicle.status} /></td>
                    <td>
                      <div className="row-actions">
                        {canOperate && vehicle.status === 'AVAILABLE' && <button className="ghost small" onClick={() => openAssign(vehicle)}><UserRoundCheck size={14} /> Assign</button>}
                        {canOperate && vehicle.status === 'ASSIGNED' && <button className="ghost small" onClick={() => release(vehicle)}>Release</button>}
                        {canManage && vehicle.status !== 'IN_SERVICE' && vehicle.status !== 'ASSIGNED' && <button className="ghost small" onClick={() => changeStatus(vehicle, 'IN_SERVICE')}>Service</button>}
                        {canManage && vehicle.status === 'IN_SERVICE' && <button className="ghost small" onClick={() => changeStatus(vehicle, 'AVAILABLE')}>Available</button>}
                        {canOperate && <button className="icon-ghost" title="Upload document" onClick={() => setDocVehicle(vehicle)}><Upload size={15} /></button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {page && page.content.length === 0 && <div className="empty-inline">No vehicles match the current filters.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={createOpen} title="Register a vehicle" onClose={() => setCreateOpen(false)} width="760px">
        <form className="form-grid" onSubmit={createVehicle}>
          <Field label="VIN (17 characters)"><input required minLength={17} maxLength={17} value={form.vin} onChange={(e) => setForm({ ...form, vin: e.target.value.toUpperCase() })} /></Field>
          <Field label="Registration number"><input required value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value.toUpperCase() })} /></Field>
          <Field label="Make"><input required value={form.make} onChange={(e) => setForm({ ...form, make: e.target.value })} /></Field>
          <Field label="Model"><input required value={form.model} onChange={(e) => setForm({ ...form, model: e.target.value })} /></Field>
          <Field label="Model year"><input type="number" min={1980} max={2030} value={form.modelYear} onChange={(e) => setForm({ ...form, modelYear: Number(e.target.value) })} /></Field>
          <Field label="Category"><select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as VehicleCategory })}>{categories.map((c) => <option key={c}>{c}</option>)}</select></Field>
          <Field label="Registration expiry"><input type="date" value={form.registrationExpiry} onChange={(e) => setForm({ ...form, registrationExpiry: e.target.value })} /></Field>
          <Field label="Insurance provider"><input value={form.insuranceProvider} onChange={(e) => setForm({ ...form, insuranceProvider: e.target.value })} /></Field>
          <Field label="Policy number"><input value={form.insurancePolicyNumber} onChange={(e) => setForm({ ...form, insurancePolicyNumber: e.target.value })} /></Field>
          <Field label="Insurance expiry"><input type="date" value={form.insuranceExpiry} onChange={(e) => setForm({ ...form, insuranceExpiry: e.target.value })} /></Field>
          <Field label="Color"><input value={form.color} onChange={(e) => setForm({ ...form, color: e.target.value })} /></Field>
          <Field label="Notes"><input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCreateOpen(false)}>Cancel</button><button className="primary" type="submit">Register vehicle</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(assignVehicle)} title={`Assign driver to ${assignVehicle?.registrationNumber || ''}`} onClose={() => setAssignVehicle(null)}>
        <div className="stack-sm">
          <Field label="Verified available driver">
            <select value={driverId} onChange={(e) => setDriverId(e.target.value)}>
              <option value="">Select driver</option>
              {drivers.map((driver) => <option value={driver.id} key={driver.id}>{driver.fullName} · {driver.licenseNumber}</option>)}
            </select>
          </Field>
          {drivers.length === 0 && <div className="alert warning">No verified drivers are currently available.</div>}
          <button className="primary full" disabled={!driverId} onClick={assign}>Confirm assignment</button>
        </div>
      </Modal>

      <Modal open={Boolean(docVehicle)} title={`Secure documents · ${docVehicle?.registrationNumber || ''}`} onClose={() => setDocVehicle(null)}>
        <form className="stack-sm" onSubmit={uploadDoc}>
          <Field label="Document type"><select value={documentType} onChange={(e) => setDocumentType(e.target.value)}>{['REGISTRATION', 'INSURANCE', 'PERMIT', 'SERVICE_RECORD', 'OTHER'].map((d) => <option key={d}>{d}</option>)}</select></Field>
          <Field label="File" hint="PDF, JPG, PNG, DOC or XLS. Maximum 10MB."><input type="file" accept=".pdf,.jpg,.jpeg,.png,.doc,.docx,.xls,.xlsx" required onChange={(e) => setFile(e.target.files?.[0] || null)} /></Field>
          <button className="primary full" type="submit">Upload securely</button>
        </form>
      </Modal>
    </div>
  )
}
