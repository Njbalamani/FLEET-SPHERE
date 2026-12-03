import { useEffect, useState } from 'react'
import { AlertTriangle, Fuel, Gauge, Plus, Search } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { FuelAlert, FuelEfficiency, FuelRecord, PagedResponse, Vehicle } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime, money, number, toIso } from '../lib/format'
import { useAuth } from '../context/AuthContext'

type Tab = 'records' | 'efficiency' | 'alerts'

export function FuelPage() {
  const { user } = useAuth()
  const canRecord = ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'FINANCE_OFFICER'].includes(user?.role || '')
  const [tab, setTab] = useState<Tab>('records')
  const [page, setPage] = useState<PagedResponse<FuelRecord> | null>(null)
  const [efficiency, setEfficiency] = useState<FuelEfficiency[]>([])
  const [alerts, setAlerts] = useState<FuelAlert[]>([])
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [vehicleFilter, setVehicleFilter] = useState('')
  const [recordOpen, setRecordOpen] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [form, setForm] = useState({ vehicleId: '', purchaseDate: '', liters: '', pricePerLiter: '', odometerKm: '', station: '', paymentReference: '', notes: '' })

  const load = async () => {
    setLoading(true)
    try {
      const [records, vehiclePage, efficiencyResponse, alertResponse] = await Promise.all([
        api.get<PagedResponse<FuelRecord>>('/api/fuel', { params: { page: pageNumber, size: 10, sort: 'purchaseDate,desc', vehicleId: vehicleFilter || undefined } }),
        api.get<PagedResponse<Vehicle>>('/api/vehicles', { params: { size: 100 } }),
        api.get<FuelEfficiency[]>('/api/fuel/efficiency', { params: { vehicleId: vehicleFilter || undefined } }),
        api.get<FuelAlert[]>('/api/fuel/alerts'),
      ])
      setPage(records.data)
      setVehicles(vehiclePage.data.content)
      setEfficiency(efficiencyResponse.data)
      setAlerts(alertResponse.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, vehicleFilter])

  const record = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/fuel', {
        ...form,
        purchaseDate: toIso(form.purchaseDate),
        liters: Number(form.liters),
        pricePerLiter: Number(form.pricePerLiter),
        odometerKm: form.odometerKm ? Number(form.odometerKm) : undefined,
      })
      setRecordOpen(false)
      setForm({ vehicleId: '', purchaseDate: '', liters: '', pricePerLiter: '', odometerKm: '', station: '', paymentReference: '', notes: '' })
      setNotice('Fuel purchase recorded')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const acknowledge = async (alert: FuelAlert) => {
    try {
      await api.patch(`/api/fuel/alerts/${alert.id}/acknowledge`)
      setNotice('Fuel alert acknowledged')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const activeAlerts = alerts.filter((a) => !a.acknowledged)

  return (
    <div className="stack">
      <PageHeader
        title="Fuel management"
        subtitle="Purchases, efficiency analytics and abnormal consumption alerts."
        actions={canRecord && <button className="primary" onClick={() => setRecordOpen(true)}><Plus size={16} /> Record fuel</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="metric-strip">
        <div><Fuel /><span>Records in view</span><strong>{page?.totalElements ?? 0}</strong></div>
        <div><Gauge /><span>Average efficiency</span><strong>{efficiency.length ? `${number(efficiency.reduce((sum, e) => sum + e.kmPerLiter, 0) / efficiency.length, 2)} km/L` : '—'}</strong></div>
        <div><AlertTriangle /><span>Open alerts</span><strong>{activeAlerts.length}</strong></div>
        <div><Fuel /><span>Total liters</span><strong>{number(efficiency.reduce((sum, e) => sum + e.totalLiters, 0), 1)} L</strong></div>
      </div>

      <div className="tabs">
        <button className={tab === 'records' ? 'active' : ''} onClick={() => setTab('records')}>Purchase records</button>
        <button className={tab === 'efficiency' ? 'active' : ''} onClick={() => setTab('efficiency')}>Efficiency</button>
        <button className={tab === 'alerts' ? 'active' : ''} onClick={() => setTab('alerts')}>Alerts {activeAlerts.length > 0 && <em>{activeAlerts.length}</em>}</button>
      </div>

      {tab === 'records' && (
        <>
          <div className="toolbar">
            <div className="search-box"><Search size={17} /><input placeholder="Filter by station not supported server-side" disabled /></div>
            <select value={vehicleFilter} onChange={(e) => { setVehicleFilter(e.target.value); setPageNumber(0) }}><option value="">All vehicles</option>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber}</option>)}</select>
          </div>
          <div className="card table-card">
            {loading ? <Spinner /> : (
              <>
                <table>
                  <thead><tr><th>Vehicle</th><th>Purchase date</th><th>Station</th><th>Liters</th><th>Price / L</th><th>Amount</th><th>Odometer</th></tr></thead>
                  <tbody>
                    {page?.content.map((record) => (
                      <tr key={record.id}>
                        <td><strong className="mono">{record.vehicleRegistration}</strong></td>
                        <td>{dateTime(record.purchaseDate)}</td>
                        <td>{record.station || '—'}</td>
                        <td>{number(record.liters, 2)} L</td>
                        <td>{money(record.pricePerLiter)}</td>
                        <td><strong>{money(record.amount)}</strong></td>
                        <td>{record.odometerKm ? `${number(record.odometerKm)} km` : '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                {page && page.content.length === 0 && <div className="empty-inline">No fuel purchases recorded.</div>}
                {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
              </>
            )}
          </div>
        </>
      )}

      {tab === 'efficiency' && (
        <div className="card table-card">
          <table>
            <thead><tr><th>Vehicle</th><th>Records</th><th>Distance</th><th>Liters</th><th>km / L</th><th>L / 100 km</th><th>Avg price</th><th>Spend</th></tr></thead>
            <tbody>
              {efficiency.map((row) => (
                <tr key={row.vehicleId}>
                  <td><strong className="mono">{row.registrationNumber}</strong></td>
                  <td>{row.recordCount}</td>
                  <td>{number(row.distanceKm, 1)} km</td>
                  <td>{number(row.totalLiters, 2)} L</td>
                  <td><strong>{number(row.kmPerLiter, 2)}</strong></td>
                  <td>{number(row.litersPer100Km, 2)}</td>
                  <td>{money(row.averagePricePerLiter)}</td>
                  <td>{money(row.totalAmount)}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {efficiency.length === 0 && <div className="empty-inline">Record fuel purchases with odometer readings to calculate efficiency.</div>}
        </div>
      )}

      {tab === 'alerts' && (
        <div className="card table-card">
          <table>
            <thead><tr><th>Vehicle</th><th>Type</th><th>Message</th><th>Observed</th><th>Threshold</th><th>Occurred</th><th>Status</th><th></th></tr></thead>
            <tbody>
              {alerts.map((alert) => (
                <tr key={alert.id}>
                  <td><strong className="mono">{alert.vehicleRegistration}</strong></td>
                  <td><Badge value={alert.type} /></td>
                  <td>{alert.message}</td>
                  <td>{number(alert.observedValue, 2)}</td>
                  <td>{number(alert.thresholdValue, 2)}</td>
                  <td>{dateTime(alert.occurredAt)}</td>
                  <td><Badge value={alert.acknowledged ? 'ACKNOWLEDGED' : 'OPEN'} /></td>
                  <td>{!alert.acknowledged && <button className="ghost small" onClick={() => acknowledge(alert)}>Acknowledge</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {alerts.length === 0 && <div className="empty-inline">No abnormal fuel consumption detected.</div>}
        </div>
      )}

      <Modal open={recordOpen} title="Record fuel purchase" onClose={() => setRecordOpen(false)} width="720px">
        <form className="form-grid" onSubmit={record}>
          <Field label="Vehicle"><select required value={form.vehicleId} onChange={(e) => setForm({ ...form, vehicleId: e.target.value })}><option value="">Select vehicle</option>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber} · {v.make} {v.model}</option>)}</select></Field>
          <Field label="Purchase date"><input type="datetime-local" required value={form.purchaseDate} onChange={(e) => setForm({ ...form, purchaseDate: e.target.value })} /></Field>
          <Field label="Liters"><input type="number" step="0.01" min="0.01" required value={form.liters} onChange={(e) => setForm({ ...form, liters: e.target.value })} /></Field>
          <Field label="Price per liter"><input type="number" step="0.01" min="0.01" required value={form.pricePerLiter} onChange={(e) => setForm({ ...form, pricePerLiter: e.target.value })} /></Field>
          <Field label="Odometer (km)" hint="Used for efficiency and abnormal usage detection."><input type="number" min="0" value={form.odometerKm} onChange={(e) => setForm({ ...form, odometerKm: e.target.value })} /></Field>
          <Field label="Station"><input value={form.station} onChange={(e) => setForm({ ...form, station: e.target.value })} /></Field>
          <Field label="Payment reference"><input value={form.paymentReference} onChange={(e) => setForm({ ...form, paymentReference: e.target.value })} /></Field>
          <Field label="Notes"><input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
          <div className="form-actions"><span className="muted">Estimated amount {money(Number(form.liters) * Number(form.pricePerLiter))}</span><button className="primary" type="submit">Record purchase</button></div>
        </form>
      </Modal>
    </div>
  )
}
