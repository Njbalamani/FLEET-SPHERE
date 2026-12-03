import { Fragment, useEffect, useMemo, useState } from 'react'
import { CircleMarker, MapContainer, Polyline, Popup, TileLayer, Tooltip } from 'react-leaflet'
import { MapPinned, Navigation, Plus, Search, Timer, Waypoints } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { GpsPosition, PagedResponse, Route, Vehicle } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { money, number } from '../lib/format'
import { useAuth } from '../context/AuthContext'

export function RoutesPage() {
  const { user } = useAuth()
  const canManage = ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER'].includes(user?.role || '')
  const [page, setPage] = useState<PagedResponse<Route> | null>(null)
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [pageNumber, setPageNumber] = useState(0)
  const [selected, setSelected] = useState<Route | null>(null)
  const [createOpen, setCreateOpen] = useState(false)
  const [simulateOpen, setSimulateOpen] = useState(false)
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [simVehicle, setSimVehicle] = useState('')
  const [simRoute, setSimRoute] = useState('')
  const [progress, setProgress] = useState(0.5)
  const [speed, setSpeed] = useState(65)
  const [gps, setGps] = useState<GpsPosition | null>(null)
  const [compare, setCompare] = useState<Route[]>([])
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [form, setForm] = useState({
    name: '', origin: '', destination: '', originLatitude: '', originLongitude: '',
    destinationLatitude: '', destinationLongitude: '', distanceKm: '', estimatedMinutes: '',
    tollCost: '', waypoints: '', notes: '',
  })

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<Route>>('/api/routes', {
        params: { page: pageNumber, size: 10, sort: 'createdAt,desc', search: search || undefined },
      })
      setPage(response.data)
      if (!selected && response.data.content.length > 0) setSelected(response.data.content[0])
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, search])

  const create = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/routes', {
        ...form,
        originLatitude: form.originLatitude ? Number(form.originLatitude) : undefined,
        originLongitude: form.originLongitude ? Number(form.originLongitude) : undefined,
        destinationLatitude: form.destinationLatitude ? Number(form.destinationLatitude) : undefined,
        destinationLongitude: form.destinationLongitude ? Number(form.destinationLongitude) : undefined,
        distanceKm: Number(form.distanceKm),
        estimatedMinutes: Number(form.estimatedMinutes),
        tollCost: form.tollCost ? Number(form.tollCost) : undefined,
      })
      setCreateOpen(false)
      setNotice('Route blueprint created')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openSimulate = async (route?: Route) => {
    setSimulateOpen(true)
    setSimRoute(route?.id || selected?.id || '')
    setGps(null)
    const response = await api.get<PagedResponse<Vehicle>>('/api/vehicles', { params: { size: 100 } })
    setVehicles(response.data.content)
    if (!simVehicle && response.data.content[0]) setSimVehicle(response.data.content[0].id)
  }

  const simulate = async () => {
    try {
      const response = await api.post<GpsPosition>('/api/routes/simulate', {
        vehicleId: simVehicle, routeId: simRoute, progress, speedKph: speed,
      })
      setGps(response.data)
      setNotice('GPS position simulated and stored')
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const compareRoutes = (route: Route) => {
    setCompare((current) => {
      const exists = current.find((r) => r.id === route.id)
      if (exists) return current.filter((r) => r.id !== route.id)
      return [...current, route].slice(-3)
    })
  }

  const mapRoutes = useMemo(() => (compare.length ? compare : selected ? [selected] : []), [compare, selected])
  const first = mapRoutes.find((r) => r.originLatitude != null && r.originLongitude != null)
  const center: [number, number] = first && first.originLatitude != null && first.originLongitude != null
    ? [first.originLatitude, first.originLongitude]
    : [20.5937, 78.9629]

  return (
    <div className="stack">
      <PageHeader
        title="Routes & GPS"
        subtitle="Reusable route blueprints, multi-route comparison and simulated GPS telemetry."
        actions={canManage && (
          <>
            <button className="secondary" onClick={() => openSimulate()}><Navigation size={16} /> Simulate GPS</button>
            <button className="primary" onClick={() => setCreateOpen(true)}><Plus size={16} /> New route</button>
          </>
        )}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Search route, origin or destination" value={search} onChange={(e) => { setSearch(e.target.value); setPageNumber(0) }} /></div>
        {compare.length > 0 && <button className="ghost" onClick={() => setCompare([])}>Clear comparison ({compare.length})</button>}
      </div>

      <div className="route-layout">
        <div className="card table-card route-table">
          {loading ? <Spinner /> : (
            <>
              <table>
                <thead><tr><th>Route</th><th>Distance</th><th>Duration</th><th>Toll</th><th>Compare</th></tr></thead>
                <tbody>
                  {page?.content.map((route) => (
                    <tr key={route.id} className={selected?.id === route.id ? 'selected-row' : ''} onClick={() => setSelected(route)}>
                      <td><strong>{route.routeNumber}</strong><span className="sub">{route.name}</span><span className="sub">{route.origin} → {route.destination}</span></td>
                      <td>{number(route.distanceKm, 1)} km</td>
                      <td>{Math.floor(route.estimatedMinutes / 60)}h {route.estimatedMinutes % 60}m</td>
                      <td>{money(route.tollCost)}</td>
                      <td><input type="checkbox" checked={compare.some((r) => r.id === route.id)} onChange={() => compareRoutes(route)} onClick={(e) => e.stopPropagation()} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
            </>
          )}
        </div>

        <div className="card map-card">
          <MapContainer key={center.join(',')} center={center} zoom={6} scrollWheelZoom className="map">
            <TileLayer attribution='&copy; OpenStreetMap contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
            {mapRoutes.map((route) => {
              const origin: [number, number] | null = route.originLatitude != null && route.originLongitude != null ? [route.originLatitude, route.originLongitude] : null
              const destination: [number, number] | null = route.destinationLatitude != null && route.destinationLongitude != null ? [route.destinationLatitude, route.destinationLongitude] : null
              return (
                <Fragment key={route.id}>
                  {origin && <CircleMarker center={origin} radius={8} pathOptions={{ color: '#6366f1', fillColor: '#6366f1', fillOpacity: 1 }}><Popup>{route.origin}</Popup><Tooltip permanent direction="top">{route.routeNumber} origin</Tooltip></CircleMarker>}
                  {destination && <CircleMarker center={destination} radius={8} pathOptions={{ color: '#25b981', fillColor: '#25b981', fillOpacity: 1 }}><Popup>{route.destination}</Popup></CircleMarker>}
                  {origin && destination && <Polyline positions={[origin, destination]} pathOptions={{ color: '#6366f1', dashArray: route.id === selected?.id ? undefined : '6 8', weight: 3 }} />}
                </Fragment>
              )
            })}
            {gps && <CircleMarker center={[gps.latitude, gps.longitude]} radius={10} pathOptions={{ color: '#f59e0b', fillColor: '#f59e0b', fillOpacity: 1 }}><Popup>Simulated vehicle position · {gps.speedKph} km/h</Popup></CircleMarker>}
          </MapContainer>
          {mapRoutes.length === 0 && <div className="map-overlay">Select or create a route with coordinates to display the map.</div>}
          <div className="map-legend">
            {mapRoutes.map((r) => <span key={r.id}><i />{r.routeNumber} · {number(r.distanceKm, 0)} km</span>)}
          </div>
        </div>
      </div>

      {compare.length > 0 && (
        <div className="card">
          <div className="card-head"><div><h2>Route comparison</h2><p>Distance, duration, toll and speed trade-offs.</p></div></div>
          <table>
            <thead><tr><th>Route</th><th>Distance</th><th>Duration</th><th>Toll</th><th>Average speed</th></tr></thead>
            <tbody>
              {compare.map((route) => (
                <tr key={route.id}>
                  <td><strong>{route.routeNumber}</strong><span className="sub">{route.name}</span></td>
                  <td>{number(route.distanceKm, 1)} km</td>
                  <td>{route.estimatedMinutes} min</td>
                  <td>{money(route.tollCost)}</td>
                  <td>{number(route.distanceKm / (route.estimatedMinutes / 60), 1)} km/h</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="card">
        <div className="card-head"><div><h2>Route blueprints</h2><p>Select a row to visualize it, tick up to three routes to compare.</p></div></div>
        <div className="route-stats">
          <div><MapPinned /><span>Selected</span><strong>{selected?.routeNumber || '—'}</strong></div>
          <div><Waypoints /><span>Total distance</span><strong>{selected ? `${number(selected.distanceKm, 1)} km` : '—'}</strong></div>
          <div><Timer /><span>Estimated time</span><strong>{selected ? `${selected.estimatedMinutes} min` : '—'}</strong></div>
          <div><Navigation /><span>Status</span><Badge value={selected?.status} /></div>
        </div>
      </div>

      <Modal open={createOpen} title="Create route blueprint" onClose={() => setCreateOpen(false)} width="780px">
        <form className="form-grid" onSubmit={create}>
          <Field label="Route name"><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
          <Field label="Origin"><input required value={form.origin} onChange={(e) => setForm({ ...form, origin: e.target.value })} /></Field>
          <Field label="Destination"><input required value={form.destination} onChange={(e) => setForm({ ...form, destination: e.target.value })} /></Field>
          <Field label="Distance (km)"><input type="number" step="0.1" min="0.1" required value={form.distanceKm} onChange={(e) => setForm({ ...form, distanceKm: e.target.value })} /></Field>
          <Field label="Estimated minutes"><input type="number" min="1" required value={form.estimatedMinutes} onChange={(e) => setForm({ ...form, estimatedMinutes: e.target.value })} /></Field>
          <Field label="Toll cost"><input type="number" step="0.01" min="0" value={form.tollCost} onChange={(e) => setForm({ ...form, tollCost: e.target.value })} /></Field>
          <Field label="Origin latitude"><input type="number" step="any" value={form.originLatitude} onChange={(e) => setForm({ ...form, originLatitude: e.target.value })} /></Field>
          <Field label="Origin longitude"><input type="number" step="any" value={form.originLongitude} onChange={(e) => setForm({ ...form, originLongitude: e.target.value })} /></Field>
          <Field label="Destination latitude"><input type="number" step="any" value={form.destinationLatitude} onChange={(e) => setForm({ ...form, destinationLatitude: e.target.value })} /></Field>
          <Field label="Destination longitude"><input type="number" step="any" value={form.destinationLongitude} onChange={(e) => setForm({ ...form, destinationLongitude: e.target.value })} /></Field>
          <Field label="Waypoints"><input placeholder="Comma-separated stops" value={form.waypoints} onChange={(e) => setForm({ ...form, waypoints: e.target.value })} /></Field>
          <Field label="Notes"><input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCreateOpen(false)}>Cancel</button><button className="primary" type="submit">Create route</button></div>
        </form>
      </Modal>

      <Modal open={simulateOpen} title="Simulate GPS telemetry" onClose={() => setSimulateOpen(false)}>
        <div className="stack-sm">
          <Field label="Vehicle"><select value={simVehicle} onChange={(e) => setSimVehicle(e.target.value)}>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber}</option>)}</select></Field>
          <Field label="Route"><select value={simRoute} onChange={(e) => setSimRoute(e.target.value)}><option value="">Select route</option>{page?.content.map((r) => <option key={r.id} value={r.id}>{r.routeNumber} · {r.name}</option>)}</select></Field>
          <Field label={`Progress · ${Math.round(progress * 100)}%`}><input type="range" min="0" max="1" step="0.05" value={progress} onChange={(e) => setProgress(Number(e.target.value))} /></Field>
          <Field label="Speed (km/h)"><input type="number" min="0" value={speed} onChange={(e) => setSpeed(Number(e.target.value))} /></Field>
          {gps && <div className="alert info">Position {gps.latitude.toFixed(4)}, {gps.longitude.toFixed(4)} · recorded {new Date(gps.recordedAt).toLocaleTimeString()}</div>}
          <button className="primary full" disabled={!simVehicle || !simRoute} onClick={simulate}>Generate GPS point</button>
        </div>
      </Modal>
    </div>
  )
}
