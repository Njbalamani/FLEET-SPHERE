import { useEffect, useState } from 'react'
import { Plus, Search, ShieldCheck, UserCog } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { PagedResponse, Role, User } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime } from '../lib/format'

const roles: Role[] = ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER', 'DRIVER', 'MAINTENANCE_ENGINEER', 'FINANCE_OFFICER']

const emptyCreate = { email: '', password: '', fullName: '', phone: '', employeeCode: '', department: '', jobTitle: '', role: 'DRIVER' as Role }

export function UsersPage() {
  const [page, setPage] = useState<PagedResponse<User> | null>(null)
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [search, setSearch] = useState('')
  const [role, setRole] = useState('')
  const [active, setActive] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [editUser, setEditUser] = useState<User | null>(null)
  const [form, setForm] = useState(emptyCreate)
  const [editForm, setEditForm] = useState({ email: '', fullName: '', phone: '', employeeCode: '', department: '', jobTitle: '', role: 'DRIVER' as Role, active: true })

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<User>>('/api/users', {
        params: { page: pageNumber, size: 10, sort: 'createdAt,desc', search: search || undefined, role: role || undefined, active: active || undefined },
      })
      setPage(response.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, search, role, active])

  const create = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/users', form)
      setCreateOpen(false)
      setForm(emptyCreate)
      setNotice('User account created')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const saveEdit = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!editUser) return
    try {
      await api.put(`/api/users/${editUser.id}`, editForm)
      setEditUser(null)
      setNotice('User updated')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const deactivate = async (user: User) => {
    try {
      await api.patch(`/api/users/${user.id}/deactivate`)
      setNotice('User deactivated')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openEdit = (user: User) => {
    setEditUser(user)
    setEditForm({ email: user.email, fullName: user.fullName, phone: user.phone || '', employeeCode: user.employeeCode || '', department: user.department || '', jobTitle: user.jobTitle || '', role: user.role, active: user.active })
  }

  return (
    <div className="stack">
      <PageHeader
        title="Users & roles"
        subtitle="Enterprise identities, role-based access and account lifecycle."
        actions={<button className="primary" onClick={() => setCreateOpen(true)}><Plus size={16} /> Create user</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Search name, email, employee code" value={search} onChange={(e) => { setSearch(e.target.value); setPageNumber(0) }} /></div>
        <select value={role} onChange={(e) => { setRole(e.target.value); setPageNumber(0) }}><option value="">All roles</option>{roles.map((r) => <option key={r}>{r}</option>)}</select>
        <select value={active} onChange={(e) => { setActive(e.target.value); setPageNumber(0) }}><option value="">Any status</option><option value="true">Active</option><option value="false">Inactive</option></select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>User</th><th>Role</th><th>Department</th><th>Employee code</th><th>Last login</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {page?.content.map((user) => (
                  <tr key={user.id}>
                    <td><div className="entity"><span className="entity-icon round"><UserCog size={16} /></span><div><strong>{user.fullName}</strong><span>{user.email}</span></div></div></td>
                    <td><Badge value={user.role} /></td>
                    <td>{user.department || '—'}<span className="sub">{user.jobTitle || ''}</span></td>
                    <td className="mono">{user.employeeCode || '—'}</td>
                    <td>{user.lastLoginAt ? dateTime(user.lastLoginAt) : 'Never'}</td>
                    <td><Badge value={user.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                    <td>
                      <div className="row-actions">
                        <button className="ghost small" onClick={() => openEdit(user)}>Edit</button>
                        {user.active && <button className="ghost small danger" onClick={() => deactivate(user)}>Deactivate</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {page && page.content.length === 0 && <div className="empty-inline">No users match the current filters.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <div className="card role-guide">
        <div className="card-head"><div><h2>Role responsibilities</h2><p>Access is enforced by the backend on every endpoint.</p></div><ShieldCheck size={20} /></div>
        <div className="role-grid">
          <div><strong>Super admin</strong><span>Full control including user administration.</span></div>
          <div><strong>Fleet manager</strong><span>Vehicles, drivers, trips, shipments and finance oversight.</span></div>
          <div><strong>Operations manager</strong><span>Dispatch, assignment, logistics and customer coordination.</span></div>
          <div><strong>Driver</strong><span>Assigned trips, shipment milestones and delivery confirmation.</span></div>
          <div><strong>Maintenance engineer</strong><span>Schedules, repairs, parts and workshop records.</span></div>
          <div><strong>Finance officer</strong><span>Fuel costs, expense approval, invoicing and payments.</span></div>
        </div>
      </div>

      <Modal open={createOpen} title="Create user account" onClose={() => setCreateOpen(false)} width="720px">
        <form className="form-grid" onSubmit={create}>
          <Field label="Full name"><input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></Field>
          <Field label="Email"><input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></Field>
          <Field label="Temporary password" hint="Minimum 8 characters."><input type="password" minLength={8} required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></Field>
          <Field label="Role"><select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value as Role })}>{roles.map((r) => <option key={r}>{r}</option>)}</select></Field>
          <Field label="Phone"><input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></Field>
          <Field label="Employee code"><input value={form.employeeCode} onChange={(e) => setForm({ ...form, employeeCode: e.target.value })} /></Field>
          <Field label="Department"><input value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} /></Field>
          <Field label="Job title"><input value={form.jobTitle} onChange={(e) => setForm({ ...form, jobTitle: e.target.value })} /></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setCreateOpen(false)}>Cancel</button><button className="primary" type="submit">Create user</button></div>
        </form>
      </Modal>

      <Modal open={Boolean(editUser)} title={`Edit ${editUser?.fullName || ''}`} onClose={() => setEditUser(null)} width="720px">
        <form className="form-grid" onSubmit={saveEdit}>
          <Field label="Full name"><input required value={editForm.fullName} onChange={(e) => setEditForm({ ...editForm, fullName: e.target.value })} /></Field>
          <Field label="Email"><input type="email" required value={editForm.email} onChange={(e) => setEditForm({ ...editForm, email: e.target.value })} /></Field>
          <Field label="Role"><select value={editForm.role} onChange={(e) => setEditForm({ ...editForm, role: e.target.value as Role })}>{roles.map((r) => <option key={r}>{r}</option>)}</select></Field>
          <Field label="Phone"><input value={editForm.phone} onChange={(e) => setEditForm({ ...editForm, phone: e.target.value })} /></Field>
          <Field label="Employee code"><input value={editForm.employeeCode} onChange={(e) => setEditForm({ ...editForm, employeeCode: e.target.value })} /></Field>
          <Field label="Department"><input value={editForm.department} onChange={(e) => setEditForm({ ...editForm, department: e.target.value })} /></Field>
          <Field label="Job title"><input value={editForm.jobTitle} onChange={(e) => setEditForm({ ...editForm, jobTitle: e.target.value })} /></Field>
          <Field label="Account active"><select value={String(editForm.active)} onChange={(e) => setEditForm({ ...editForm, active: e.target.value === 'true' })}><option value="true">Active</option><option value="false">Inactive</option></select></Field>
          <div className="form-actions"><button type="button" className="secondary" onClick={() => setEditUser(null)}>Cancel</button><button className="primary" type="submit">Save changes</button></div>
        </form>
      </Modal>
    </div>
  )
}
