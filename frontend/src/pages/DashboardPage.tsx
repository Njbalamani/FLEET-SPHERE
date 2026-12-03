import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import {
  ArrowUpRight,
  Boxes,
  CircleDollarSign,
  Fuel,
  Gauge,
  Route,
  Truck,
  Users,
  Wrench,
} from 'lucide-react'
import { api } from '../lib/api'
import type { Dashboard, Shipment, Trip } from '../types'
import { money, number, dateTime } from '../lib/format'
import { Badge, PageHeader, Spinner, StatCard } from '../components/ui'
import { useAuth } from '../context/AuthContext'

export function DashboardPage() {
  const { user } = useAuth()
  const [data, setData] = useState<Dashboard | null>(null)
  const [trips, setTrips] = useState<Trip[]>([])
  const [shipments, setShipments] = useState<Shipment[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    const load = async () => {
      try {
        const [dashboard, tripPage, shipmentPage] = await Promise.all([
          api.get<Dashboard>('/api/analytics/dashboard'),
          api.get('/api/trips', { params: { size: 5, sort: 'createdAt,desc' } }),
          api.get('/api/shipments', { params: { size: 5, sort: 'createdAt,desc' } }),
        ])
        setData(dashboard.data)
        setTrips(tripPage.data.content)
        setShipments(shipmentPage.data.content)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load dashboard')
      }
    }
    void load()
  }, [])

  const fleetData = useMemo(() => {
    if (!data) return []
    return [
      { name: 'Available', value: data.availableVehicles, color: '#25b981' },
      { name: 'In service', value: data.inServiceVehicles, color: '#f59e0b' },
      {
        name: 'Assigned / other',
        value: Math.max(0, data.totalVehicles - data.availableVehicles - data.inServiceVehicles),
        color: '#6366f1',
      },
    ]
  }, [data])

  if (error) return <div className="alert error">{error}</div>
  if (!data) return <Spinner label="Loading live fleet metrics" />

  return (
    <div className="stack">
      <PageHeader
        title={`Good ${new Date().getHours() < 12 ? 'morning' : new Date().getHours() < 18 ? 'afternoon' : 'evening'}, ${user?.fullName.split(' ')[0]}`}
        subtitle="Live operational metrics calculated from fleet, trip, fuel, maintenance, shipment and finance records."
        actions={
          <>
            <Link className="secondary" to="/trips">Dispatch a trip <ArrowUpRight size={16} /></Link>
            <Link className="primary" to="/shipments">New shipment <ArrowUpRight size={16} /></Link>
          </>
        }
      />

      <section className="stats-grid">
        <StatCard label="Total vehicles" value={number(data.totalVehicles)} hint={`${number(data.activeVehicles)} active`} icon={<Truck />} tone="indigo" />
        <StatCard label="Available now" value={number(data.availableVehicles)} hint={`${data.fleetUtilizationPercent}% utilization`} icon={<Gauge />} tone="emerald" />
        <StatCard label="Ongoing trips" value={number(data.ongoingTrips)} hint={`${number(data.completedTrips)} completed`} icon={<Route />} tone="amber" />
        <StatCard label="Delivered shipments" value={number(data.deliveredShipments)} hint={`${number(data.delayedShipments)} delayed`} icon={<Boxes />} tone="sky" />
        <StatCard label="Fuel expenditure" value={money(data.fuelExpense)} hint="selected reporting window" icon={<Fuel />} tone="rose" />
        <StatCard label="Maintenance spend" value={money(data.maintenanceExpense)} hint="service records" icon={<Wrench />} tone="violet" />
        <StatCard label="Collected payments" value={money(data.collectedPayments)} hint={`${money(data.invoicedRevenue)} invoiced`} icon={<CircleDollarSign />} tone="teal" />
        <StatCard label="Driver performance" value={`${data.averageDriverPerformance}%`} hint={`${data.availableDrivers} drivers available`} icon={<Users />} tone="slate" />
      </section>

      <section className="dashboard-grid">
        <div className="card chart-card wide">
          <div className="card-head">
            <div><h2>Monthly operations</h2><p>Trips, deliveries, revenue and cost from live records.</p></div>
            <span className="pill subtle">12 month view</span>
          </div>
          <div className="chart">
            <ResponsiveContainer width="100%" height={290}>
              <AreaChart data={data.monthlyReports}>
                <defs>
                  <linearGradient id="revenueFill" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#6366f1" stopOpacity={0.28} />
                    <stop offset="95%" stopColor="#6366f1" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#e8ebf2" vertical={false} />
                <XAxis dataKey="month" tickLine={false} axisLine={false} tick={{ fontSize: 12, fill: '#64748b' }} />
                <YAxis tickLine={false} axisLine={false} tick={{ fontSize: 12, fill: '#64748b' }} />
                <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid #e8ebf2' }} />
                <Area type="monotone" dataKey="revenue" stroke="#6366f1" strokeWidth={2.5} fill="url(#revenueFill)" />
                <Area type="monotone" dataKey="fuelExpense" stroke="#f59e0b" strokeWidth={2} fillOpacity={0} />
                <Area type="monotone" dataKey="maintenanceExpense" stroke="#ec4899" strokeWidth={2} fillOpacity={0} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
          <div className="legend">
            <span><i style={{ background: '#6366f1' }} />Revenue</span>
            <span><i style={{ background: '#f59e0b' }} />Fuel</span>
            <span><i style={{ background: '#ec4899' }} />Maintenance</span>
          </div>
        </div>

        <div className="card chart-card">
          <div className="card-head"><div><h2>Fleet availability</h2><p>Current status distribution.</p></div></div>
          <div className="chart donut">
            <ResponsiveContainer width="100%" height={230}>
              <PieChart>
                <Pie data={fleetData} dataKey="value" innerRadius={62} outerRadius={92} paddingAngle={4} strokeWidth={0}>
                  {fleetData.map((entry) => <Cell key={entry.name} fill={entry.color} />)}
                </Pie>
                <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid #e8ebf2' }} />
              </PieChart>
            </ResponsiveContainer>
            <div className="donut-center"><strong>{data.totalVehicles}</strong><span>vehicles</span></div>
          </div>
          <div className="legend column">
            {fleetData.map((entry) => <span key={entry.name}><i style={{ background: entry.color }} />{entry.name}<b>{entry.value}</b></span>)}
          </div>
        </div>
      </section>

      <section className="dashboard-grid lower">
        <div className="card chart-card">
          <div className="card-head"><div><h2>Trips and deliveries</h2><p>Monthly execution trend.</p></div></div>
          <div className="chart">
            <ResponsiveContainer width="100%" height={240}>
              <BarChart data={data.monthlyReports} barGap={6}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e8ebf2" vertical={false} />
                <XAxis dataKey="month" tickLine={false} axisLine={false} tick={{ fontSize: 12, fill: '#64748b' }} />
                <YAxis tickLine={false} axisLine={false} tick={{ fontSize: 12, fill: '#64748b' }} />
                <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid #e8ebf2' }} />
                <Bar dataKey="tripsCompleted" fill="#6366f1" radius={[5, 5, 0, 0]} />
                <Bar dataKey="deliveries" fill="#25b981" radius={[5, 5, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card">
          <div className="card-head">
            <div><h2>Recent trips</h2><p>Latest dispatch activity.</p></div>
            <Link to="/trips" className="text-link">View all</Link>
          </div>
          <div className="list">
            {trips.map((trip) => (
              <div className="list-row" key={trip.id}>
                <div className="list-icon"><Route size={17} /></div>
                <div className="grow">
                  <strong>{trip.tripNumber}</strong>
                  <span>{trip.pickupLocation} → {trip.destinationLocation} · {dateTime(trip.scheduledDeparture)}</span>
                </div>
                <Badge value={trip.status} />
              </div>
            ))}
            {trips.length === 0 && <p className="muted">No trips yet.</p>}
          </div>
        </div>

        <div className="card">
          <div className="card-head">
            <div><h2>Shipment pulse</h2><p>Recent shipment records.</p></div>
            <Link to="/shipments" className="text-link">View all</Link>
          </div>
          <div className="list">
            {shipments.map((shipment) => (
              <div className="list-row" key={shipment.id}>
                <div className="list-icon mint"><Boxes size={17} /></div>
                <div className="grow">
                  <strong>{shipment.trackingNumber}</strong>
                  <span>{shipment.customerName} · {shipment.destination}</span>
                </div>
                <Badge value={shipment.status} />
              </div>
            ))}
            {shipments.length === 0 && <p className="muted">No shipments yet.</p>}
          </div>
        </div>
      </section>
    </div>
  )
}
