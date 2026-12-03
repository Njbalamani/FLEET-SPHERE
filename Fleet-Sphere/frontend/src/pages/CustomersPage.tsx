import { useEffect, useState } from 'react'
import { Building2, Plus, Search } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Customer, PagedResponse } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateOnly } from '../lib/format'
import { useAuth } from '../context/AuthContext'

const empty = { name: '', email: '', phone: '', address: '', company: '' }

export function CustomersPage() {
  const { user } = useAuth()
  const canManage = ['SUPER_ADMIN', 'FLEET_MANAGER', 'OPERATIONS_MANAGER'].includes(user?.role || '')
  const [page, setPage] = useState<PagedResponse<Customer> | null>(null)
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [editing, setEditing] = useState<Customer | null>(null)
  const [open, setOpen] = useState(false)
  const [form, setForm] = useState(empty)

  const load = async () => {
    setLoading(true)
    try {
      const response = await api.get<PagedResponse<Customer>>('/api/customers', { params: { page: pageNumber, size: 10, sort: 'createdAt,desc' } })
      setPage(response.data)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber])

  const save = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      if (editing) await api.put(`/api/customers/${editing.id}`, form)
      else await api.post('/api/customers', form)
      setOpen(false)
      setEditing(null)
      setForm(empty)
      setNotice(editing ? 'Customer updated' : 'Customer created')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const deactivate = async (customer: Customer) => {
    try {
      await api.patch(`/api/customers/${customer.id}/deactivate`)
      setNotice('Customer deactivated')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const visible = page?.content.filter((customer) => !search || `${customer.name} ${customer.company} ${customer.email}`.toLowerCase().includes(search.toLowerCase()))

  return (
    <div className="stack">
      <PageHeader
        title="Customer directory"
        subtitle="Client accounts linked to shipments and invoices."
        actions={canManage && <button className="primary" onClick={() => { setEditing(null); setForm(empty); setOpen(true) }}><Plus size={16} /> Add customer</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="toolbar">
        <div className="search-box"><Search size={17} /><input placeholder="Filter customers" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Customer</th><th>Company</th><th>Contact</th><th>Address</th><th>Added</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {visible?.map((customer) => (
                  <tr key={customer.id}>
                    <td><div className="entity"><span className="entity-icon"><Building2 size={16} /></span><div><strong>{customer.name}</strong><span>{customer.email || 'No email'}</span></div></div></td>
                    <td>{customer.company || '—'}</td>
                    <td>{customer.phone || '—'}</td>
                    <td className="truncate">{customer.address || '—'}</td>
                    <td>{dateOnly(customer.createdAt)}</td>
                    <td><Badge value={customer.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                    <td>
                      <div className="row-actions">
                        {canManage && <button className="ghost small" onClick={() => { setEditing(customer); setForm({ name: customer.name, email: customer.email || '', phone: customer.phone || '', address: customer.address || '', company: customer.company || '' }); setOpen(true) }}>Edit</button>}
                        {canManage && customer.active && <button className="ghost small danger" onClick={() => deactivate(customer)}>Deactivate</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {visible && visible.length === 0 && <div className="empty-inline">No customers found.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={open} title={editing ? 'Edit customer' : 'Add customer'} onClose={() => setOpen(false)}>
        <form className="stack-sm" onSubmit={save}>
          <Field label="Customer name"><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
          <Field label="Company"><input value={form.company} onChange={(e) => setForm({ ...form, company: e.target.value })} /></Field>
          <Field label="Email"><input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></Field>
          <Field label="Phone"><input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></Field>
          <Field label="Address"><textarea rows={2} value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} /></Field>
          <button className="primary full" type="submit">Save customer</button>
        </form>
      </Modal>
    </div>
  )
}
