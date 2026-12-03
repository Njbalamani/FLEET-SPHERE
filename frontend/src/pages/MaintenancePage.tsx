import { useEffect, useState } from 'react'
import { ClipboardCheck, Plus, Wrench } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { MaintenanceRecord, MaintenanceSchedule, PagedResponse, RepairRequest, SparePart, User, Vehicle } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateOnly, dateTime, money, number, toIso } from '../lib/format'
import { useAuth } from '../context/AuthContext'

type Tab = 'schedules' | 'repairs' | 'records' | 'parts'
const serviceTypes = ['OIL_CHANGE', 'TIRE_ROTATION', 'BRAKE_SERVICE', 'ENGINE_REPAIR', 'INSPECTION', 'ACCIDENT_REPAIR', 'OTHER']

export function MaintenancePage() {
  const { user } = useAuth()
  const canManage = ['SUPER_ADMIN', 'FLEET_MANAGER', 'MAINTENANCE_ENGINEER'].includes(user?.role || '')
  const [tab, setTab] = useState<Tab>('schedules')
  const [schedules, setSchedules] = useState<PagedResponse<MaintenanceSchedule> | null>(null)
  const [repairs, setRepairs] = useState<PagedResponse<RepairRequest> | null>(null)
  const [records, setRecords] = useState<PagedResponse<MaintenanceRecord> | null>(null)
  const [parts, setParts] = useState<SparePart[]>([])
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [engineers, setEngineers] = useState<User[]>([])
  const [loading, setLoading] = useState(true)
  const [schedulePage, setSchedulePage] = useState(0)
  const [repairPage, setRepairPage] = useState(0)
  const [recordPage, setRecordPage] = useState(0)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [scheduleOpen, setScheduleOpen] = useState(false)
  const [repairOpen, setRepairOpen] = useState(false)
  const [completeOpen, setCompleteOpen] = useState(false)
  const [assignRepair, setAssignRepair] = useState<RepairRequest | null>(null)
  const [scheduleForm, setScheduleForm] = useState({ vehicleId: '', serviceType: 'OIL_CHANGE', dueDate: '', dueOdometerKm: '', notes: '' })
  const [repairForm, setRepairForm] = useState({ vehicleId: '', description: '', priority: 'MEDIUM' })
  const [completeForm, setCompleteForm] = useState({ repairRequestId: '', serviceType: 'OIL_CHANGE', description: '', cost: '', serviceDate: '', odometerKm: '', vendor: '', downtimeMinutes: '', sparePartId: '', quantity: '1' })
  const [assignUserId, setAssignUserId] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      const [scheduleResponse, repairResponse, recordResponse, partResponse, vehicleResponse] = await Promise.all([
        api.get<PagedResponse<MaintenanceSchedule>>('/api/maintenance/schedules', { params: { page: schedulePage, size: 10, sort: 'dueDate,asc' } }),
        api.get<PagedResponse<RepairRequest>>('/api/maintenance/repairs', { params: { page: repairPage, size: 10, sort: 'requestedAt,desc' } }),
        api.get<PagedResponse<MaintenanceRecord>>('/api/maintenance/records', { params: { page: recordPage, size: 10, sort: 'serviceDate,desc' } }),
        api.get<SparePart[]>('/api/maintenance/parts'),
        api.get<PagedResponse<Vehicle>>('/api/vehicles', { params: { size: 100 } }),
      ])
      setSchedules(scheduleResponse.data)
      setRepairs(repairResponse.data)
      setRecords(recordResponse.data)
      setParts(partResponse.data)
      setVehicles(vehicleResponse.data.content)
      if (canManage) {
        const engineerResponse = await api.get<PagedResponse<User>>('/api/users', { params: { role: 'MAINTENANCE_ENGINEER', active: true, size: 100 } })
        setEngineers(engineerResponse.data.content)
      }
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [schedulePage, repairPage, recordPage])

  const createSchedule = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/maintenance/schedules', {
        ...scheduleForm,
        dueDate: toIso(scheduleForm.dueDate),
        dueOdometerKm: scheduleForm.dueOdometerKm ? Number(scheduleForm.dueOdometerKm) : undefined,
      })
      setScheduleOpen(false)
      setNotice('Maintenance schedule created')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const createRepair = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/maintenance/repairs', repairForm)
      setRepairOpen(false)
      setNotice('Repair request submitted')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const assign = async () => {
    if (!assignRepair || !assignUserId) return
    try {
      await api.post(`/api/maintenance/repairs/${assignRepair.id}/assign`, { userId: assignUserId })
      setAssignRepair(null)
      setNotice('Repair assigned')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const complete = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/maintenance/complete', {
        repairRequestId: completeForm.repairRequestId,
        serviceType: completeForm.serviceType,
        description: completeForm.description,
        cost: Number(completeForm.cost),
        serviceDate: toIso(completeForm.serviceDate),
        odometerKm: completeForm.odometerKm ? Number(completeForm.odometerKm) : undefined,
        vendor: completeForm.vendor || undefined,
        downtimeMinutes: completeForm.downtimeMinutes ? Number(completeForm.downtimeMinutes) : undefined,
        parts: completeForm.sparePartId ? [{ sparePartId: completeForm.sparePartId, quantity: Number(completeForm.quantity) }] : [],
      })
      setCompleteOpen(false)
      setNotice('Repair completed and maintenance record created')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openComplete = (repair?: RepairRequest) => {
    setCompleteOpen(true)
    setCompleteForm({
      ...completeForm,
      repairRequestId: repair?.id || '',
      description: repair?.description || '',
    })
  }

  return (
    <div className="stack">
      <PageHeader
        title="Maintenance operations"
        subtitle="Preventive schedules, repair requests, workshop completion and spare-parts inventory."
        actions={
          <>
            <button className="secondary" onClick={() => setRepairOpen(true)}><Wrench size={16} /> Request repair</button>
            {canManage && <button className="primary" onClick={() => setScheduleOpen(true)}><Plus size={16} /> Schedule service</button>}
          </>
        }
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="metric-strip">
        <div><ClipboardCheck /><span>Scheduled</span><strong>{schedules?.totalElements ?? 0}</strong></div>
        <div><Wrench /><span>Open repairs</span><strong>{repairs?.content.filter((r) => r.status !== 'COMPLETED' && r.status !== 'CANCELLED').length ?? 0}</strong></div>
        <div><Wrench /><span>Completed records</span><strong>{records?.totalElements ?? 0}</strong></div>
        <div><ClipboardCheck /><span>Parts below reorder</span><strong>{parts.filter((p) => p.quantityInStock <= p.reorderLevel).length}</strong></div>
      </div>

      <div className="tabs">
        <button className={tab === 'schedules' ? 'active' : ''} onClick={() => setTab('schedules')}>Schedules</button>
        <button className={tab === 'repairs' ? 'active' : ''} onClick={() => setTab('repairs')}>Repairs</button>
        <button className={tab === 'records' ? 'active' : ''} onClick={() => setTab('records')}>Service history</button>
        <button className={tab === 'parts' ? 'active' : ''} onClick={() => setTab('parts')}>Spare parts</button>
      </div>

      {loading ? <Spinner /> : (
        <>
          {tab === 'schedules' && (
            <div className="card table-card">
              <table>
                <thead><tr><th>Vehicle</th><th>Service type</th><th>Due date</th><th>Due odometer</th><th>Status</th><th>Notes</th></tr></thead>
                <tbody>
                  {schedules?.content.map((s) => (
                    <tr key={s.id}>
                      <td><strong className="mono">{s.registrationNumber}</strong></td>
                      <td>{s.serviceType.replaceAll('_', ' ')}</td>
                      <td>{dateOnly(s.dueDate)}</td>
                      <td>{s.dueOdometerKm ? `${number(s.dueOdometerKm)} km` : '—'}</td>
                      <td><Badge value={s.status} /></td>
                      <td>{s.notes || '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {schedules && schedules.content.length === 0 && <div className="empty-inline">No maintenance schedules.</div>}
              {schedules && <Pagination page={schedules.page} totalPages={schedules.totalPages} totalElements={schedules.totalElements} onPage={setSchedulePage} />}
            </div>
          )}

          {tab === 'repairs' && (
            <div className="card table-card">
              <table>
                <thead><tr><th>Vehicle</th><th>Description</th><th>Priority</th><th>Status</th><th>Assigned</th><th>Requested</th><th>Actions</th></tr></thead>
                <tbody>
                  {repairs?.content.map((r) => (
                    <tr key={r.id}>
                      <td><strong className="mono">{r.registrationNumber}</strong></td>
                      <td>{r.description}</td>
                      <td><Badge value={r.priority} /></td>
                      <td><Badge value={r.status} /></td>
                      <td>{r.assignedToName || 'Unassigned'}</td>
                      <td>{dateTime(r.requestedAt)}</td>
                      <td>
                        <div className="row-actions">
                          {canManage && r.status !== 'COMPLETED' && r.status !== 'CANCELLED' && <button className="ghost small" onClick={() => { setAssignRepair(r); setAssignUserId('') }}>Assign</button>}
                          {canManage && r.status !== 'COMPLETED' && r.status !== 'CANCELLED' && <button className="ghost small" onClick={() => openComplete(r)}>Complete</button>}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {repairs && repairs.content.length === 0 && <div className="empty-inline">No repair requests.</div>}
              {repairs && <Pagination page={repairs.page} totalPages={repairs.totalPages} totalElements={repairs.totalElements} onPage={setRepairPage} />}
            </div>
          )}

          {tab === 'records' && (
            <div className="card table-card">
              <table>
                <thead><tr><th>Vehicle</th><th>Service</th><th>Description</th><th>Vendor</th><th>Cost</th><th>Odometer</th><th>Downtime</th><th>Date</th></tr></thead>
                <tbody>
                  {records?.content.map((r) => (
                    <tr key={r.id}>
                      <td><strong className="mono">{r.registrationNumber}</strong></td>
                      <td>{r.serviceType.replaceAll('_', ' ')}</td>
                      <td>{r.description}</td>
                      <td>{r.vendor || '—'}</td>
                      <td><strong>{money(r.cost)}</strong></td>
                      <td>{r.odometerKm ? `${number(r.odometerKm)} km` : '—'}</td>
                      <td>{r.downtimeMinutes ? `${number(r.downtimeMinutes)} min` : '—'}</td>
                      <td>{dateOnly(r.serviceDate)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {records && records.content.length === 0 && <div className="empty-inline">No completed maintenance records.</div>}
              {records && <Pagination page={records.page} totalPages={records.totalPages} totalElements={records.totalElements} onPage={setRecordPage} />}
            </div>
          )}

          {tab === 'parts' && (
            <div className="card table-card">
              <table>
                <thead><tr><th>SKU</th><th>Part name</th><th>In stock</th><th>Reorder level</th><th>Unit cost</th><th>Stock value</th><th>Status</th></tr></thead>
                <tbody>
                  {parts.map((part) => (
                    <tr key={part.id}>
                      <td><strong className="mono">{part.sku}</strong></td>
                      <td>{part.name}</td>
                      <td>{part.quantityInStock}</td>
                      <td>{part.reorderLevel}</td>
                      <td>{money(part.unitCost)}</td>
                      <td>{money(part.quantityInStock * part.unitCost)}</td>
                      <td><Badge value={part.quantityInStock <= part.reorderLevel ? 'REORDER' : 'IN_STOCK'} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {parts.length === 0 && <div className="empty-inline">No spare parts in inventory.</div>}
            </div>
          )}
        </>
      )}

      <Modal open={scheduleOpen} title="Schedule preventive service" onClose={() => setScheduleOpen(false)}>
        <form className="stack-sm" onSubmit={createSchedule}>
          <Field label="Vehicle"><select required value={scheduleForm.vehicleId} onChange={(e) => setScheduleForm({ ...scheduleForm, vehicleId: e.target.value })}><option value="">Select vehicle</option>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber}</option>)}</select></Field>
          <Field label="Service type"><select value={scheduleForm.serviceType} onChange={(e) => setScheduleForm({ ...scheduleForm, serviceType: e.target.value })}>{serviceTypes.map((s) => <option key={s}>{s}</option>)}</select></Field>
          <Field label="Due date"><input type="datetime-local" required value={scheduleForm.dueDate} onChange={(e) => setScheduleForm({ ...scheduleForm, dueDate: e.target.value })} /></Field>
          <Field label="Due odometer (km)"><input type="number" min="0" value={scheduleForm.dueOdometerKm} onChange={(e) => setScheduleForm({ ...scheduleForm, dueOdometerKm: e.target.value })} /></Field>
          <Field label="Notes"><textarea rows={2} value={scheduleForm.notes} onChange={(e) => setScheduleForm({ ...scheduleForm, notes: e.target.value })} /></Field>
          <button className="primary full" type="submit">Create schedule</button>
        </form>
      </Modal>

      <Modal open={repairOpen} title="Request a repair" onClose={() => setRepairOpen(false)}>
        <form className="stack-sm" onSubmit={createRepair}>
          <Field label="Vehicle"><select required value={repairForm.vehicleId} onChange={(e) => setRepairForm({ ...repairForm, vehicleId: e.target.value })}><option value="">Select vehicle</option>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber}</option>)}</select></Field>
          <Field label="Priority"><select value={repairForm.priority} onChange={(e) => setRepairForm({ ...repairForm, priority: e.target.value })}><option>LOW</option><option>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></Field>
          <Field label="Fault description"><textarea rows={3} required value={repairForm.description} onChange={(e) => setRepairForm({ ...repairForm, description: e.target.value })} /></Field>
          <button className="primary full" type="submit">Submit repair request</button>
        </form>
      </Modal>

      <Modal open={Boolean(assignRepair)} title="Assign engineer" onClose={() => setAssignRepair(null)}>
        <div className="stack-sm">
          <Field label="Maintenance engineer"><select value={assignUserId} onChange={(e) => setAssignUserId(e.target.value)}><option value="">Select engineer</option>{engineers.map((e) => <option key={e.id} value={e.id}>{e.fullName}</option>)}</select></Field>
          <button className="primary full" disabled={!assignUserId} onClick={assign}>Assign repair</button>
        </div>
      </Modal>

      <Modal open={completeOpen} title="Complete repair" onClose={() => setCompleteOpen(false)} width="740px">
        <form className="form-grid" onSubmit={complete}>
          <Field label="Repair request"><select required value={completeForm.repairRequestId} onChange={(e) => setCompleteForm({ ...completeForm, repairRequestId: e.target.value })}><option value="">Select repair</option>{repairs?.content.filter((r) => r.status !== 'COMPLETED' && r.status !== 'CANCELLED').map((r) => <option key={r.id} value={r.id}>{r.registrationNumber} · {r.description.slice(0, 40)}</option>)}</select></Field>
          <Field label="Service type"><select value={completeForm.serviceType} onChange={(e) => setCompleteForm({ ...completeForm, serviceType: e.target.value })}>{serviceTypes.map((s) => <option key={s}>{s}</option>)}</select></Field>
          <Field label="Work description"><input required value={completeForm.description} onChange={(e) => setCompleteForm({ ...completeForm, description: e.target.value })} /></Field>
          <Field label="Cost"><input type="number" step="0.01" min="0" required value={completeForm.cost} onChange={(e) => setCompleteForm({ ...completeForm, cost: e.target.value })} /></Field>
          <Field label="Service date"><input type="datetime-local" value={completeForm.serviceDate} onChange={(e) => setCompleteForm({ ...completeForm, serviceDate: e.target.value })} /></Field>
          <Field label="Odometer (km)"><input type="number" min="0" value={completeForm.odometerKm} onChange={(e) => setCompleteForm({ ...completeForm, odometerKm: e.target.value })} /></Field>
          <Field label="Vendor"><input value={completeForm.vendor} onChange={(e) => setCompleteForm({ ...completeForm, vendor: e.target.value })} /></Field>
          <Field label="Downtime (minutes)"><input type="number" min="0" value={completeForm.downtimeMinutes} onChange={(e) => setCompleteForm({ ...completeForm, downtimeMinutes: e.target.value })} /></Field>
          <Field label="Spare part used"><select value={completeForm.sparePartId} onChange={(e) => setCompleteForm({ ...completeForm, sparePartId: e.target.value })}><option value="">None</option>{parts.map((p) => <option key={p.id} value={p.id}>{p.sku} · {p.name} ({p.quantityInStock})</option>)}</select></Field>
          <Field label="Part quantity"><input type="number" min="1" value={completeForm.quantity} onChange={(e) => setCompleteForm({ ...completeForm, quantity: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCompleteOpen(false)}>Cancel</button><button className="primary" type="submit">Complete repair</button></div>
        </form>
      </Modal>
    </div>
  )
}
