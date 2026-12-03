import { useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import {
  Activity,
  BarChart3,
  Bell,
  Boxes,
  CalendarClock,
  ClipboardList,
  FileSpreadsheet,
  FileText,
  Fuel,
  Gauge,
  LogOut,
  Map,
  Menu,
  ReceiptText,
  Route as RouteIcon,
  ShieldCheck,
  Truck,
  Users,
  Warehouse,
  Wrench,
  X,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { api } from '../lib/api'
import type { Role } from '../types'
import { classNames } from '../lib/format'

type NavItem = {
  to: string
  label: string
  icon: typeof Gauge
  roles: Role[]
}

const ALL: Role[] = ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'DRIVER', 'MAINTENANCE_ENGINEER', 'FINANCE_OFFICER']

const sections: Array<{ title: string; items: NavItem[] }> = [
  {
    title: 'Overview',
    items: [{ to: '/', label: 'Dashboard', icon: Gauge, roles: ALL }],
  },
  {
    title: 'Fleet',
    items: [
      { to: '/vehicles', label: 'Vehicles', icon: Truck, roles: ALL },
      { to: '/drivers', label: 'Drivers', icon: Users, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'DRIVER'] },
    ],
  },
  {
    title: 'Operations',
    items: [
      { to: '/trips', label: 'Trips', icon: RouteIcon, roles: ALL },
      { to: '/routes', label: 'Routes & GPS', icon: Map, roles: ALL },
      { to: '/shipments', label: 'Shipments', icon: Boxes, roles: ALL },
      { to: '/customers', label: 'Customers', icon: Warehouse, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'FINANCE_OFFICER'] },
    ],
  },
  {
    title: 'Asset care',
    items: [
      { to: '/maintenance', label: 'Maintenance', icon: Wrench, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'MAINTENANCE_ENGINEER'] },
      { to: '/fuel', label: 'Fuel', icon: Fuel, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'MAINTENANCE_ENGINEER', 'FINANCE_OFFICER'] },
      { to: '/compliance', label: 'Compliance', icon: CalendarClock, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'MAINTENANCE_ENGINEER', 'FINANCE_OFFICER'] },
    ],
  },
  {
    title: 'Finance',
    items: [
      { to: '/expenses', label: 'Expenses', icon: ReceiptText, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'FINANCE_OFFICER', 'OPERATIONS_MANAGER'] },
      { to: '/invoices', label: 'Invoices', icon: FileText, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'FINANCE_OFFICER'] },
    ],
  },
  {
    title: 'Administration',
    items: [
      { to: '/users', label: 'Users & roles', icon: ShieldCheck, roles: ['SUPER_ADMIN', 'FLEET_MANAGER'] },
      { to: '/reports', label: 'Reports & exports', icon: FileSpreadsheet, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'FINANCE_OFFICER'] },
      { to: '/audit', label: 'Audit trail', icon: ClipboardList, roles: ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'FINANCE_OFFICER'] },
      { to: '/notifications', label: 'Notifications', icon: Bell, roles: ALL },
    ],
  },
]

export function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [unread, setUnread] = useState(0)

  useEffect(() => {
    setSidebarOpen(false)
    const load = async () => {
      try {
        const response = await api.get<{ data: number }>('/api/notifications/unread-count')
        setUnread(response.data.data)
      } catch {
        setUnread(0)
      }
    }
    void load()
    const timer = window.setInterval(load, 60000)
    return () => window.clearInterval(timer)
  }, [location.pathname])

  if (!user) return null
  const initials = user.fullName
    .split(' ')
    .map((part) => part[0])
    .slice(0, 2)
    .join('')

  const allowedSections = sections
    .map((section) => ({ ...section, items: section.items.filter((item) => item.roles.includes(user.role)) }))
    .filter((section) => section.items.length > 0)

  return (
    <div className="app-shell">
      <aside className={classNames('sidebar', sidebarOpen && 'open')}>
        <div className="brand">
          <div className="brand-mark">
            <Activity size={20} />
          </div>
          <div>
            <strong>FleetSphere</strong>
            <span>Enterprise logistics</span>
          </div>
          <button className="sidebar-close" onClick={() => setSidebarOpen(false)} aria-label="Close navigation">
            <X size={18} />
          </button>
        </div>
        <nav>
          {allowedSections.map((section) => (
            <div className="nav-section" key={section.title}>
              <p>{section.title}</p>
              {section.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) => classNames('nav-link', isActive && 'active')}
                >
                  <item.icon size={18} />
                  <span>{item.label}</span>
                  {item.to === '/notifications' && unread > 0 && <em>{unread}</em>}
                </NavLink>
              ))}
            </div>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="sidebar-profile">
            <div className="avatar">{initials}</div>
            <div>
              <strong>{user.fullName}</strong>
              <span>{user.role.replaceAll('_', ' ')}</span>
            </div>
          </div>
          <button
            className="logout"
            onClick={() => {
              logout()
              navigate('/login')
            }}
          >
            <LogOut size={16} /> Sign out
          </button>
        </div>
      </aside>
      {sidebarOpen && <div className="sidebar-overlay" onClick={() => setSidebarOpen(false)} />}
      <main className="main">
        <header className="topbar">
          <button className="menu-button" onClick={() => setSidebarOpen(true)} aria-label="Open navigation">
            <Menu size={20} />
          </button>
          <div className="topbar-title">
            <BarChart3 size={17} />
            <span>Operational command center</span>
          </div>
          <div className="topbar-actions">
            <button className="notification-button" onClick={() => navigate('/notifications')} aria-label="Notifications">
              <Bell size={18} />
              {unread > 0 && <span>{unread > 9 ? '9+' : unread}</span>}
            </button>
            <div className="topbar-user">
              <div className="avatar small">{initials}</div>
              <div>
                <strong>{user.fullName}</strong>
                <span>{user.jobTitle || user.role.replaceAll('_', ' ')}</span>
              </div>
            </div>
          </div>
        </header>
        <div className="content">
          <Outlet />
        </div>
      </main>
    </div>
  )
}
