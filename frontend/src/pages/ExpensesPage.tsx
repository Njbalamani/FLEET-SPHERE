import { useEffect, useState } from 'react'
import { Check, Plus, ReceiptText, Search, X } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Expense, PagedResponse, Trip, Vehicle } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateTime, money, toIso } from '../lib/format'
import { useAuth } from '../context/AuthContext'

const categories = ['FUEL', 'MAINTENANCE', 'TRIP', 'DRIVER_ALLOWANCE', 'TOLL', 'OTHER']

export function ExpensesPage() {
  const { user } = useAuth()
  const canApprove = ['SUPER_ADMIN', 'FLEET_MANAGER', 'FINANCE_OFFICER'].includes(user?.role || '')
  const [page, setPage] = useState<PagedResponse<Expense> | null>(null)
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [status, setStatus] = useState('')
  const [category, setCategory] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [open, setOpen] = useState(false)
  const [decision, setDecision] = useState<{ expense: Expense; approved: boolean } | null>(null)
  const [reason, setReason] = useState('')
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [trips, setTrips] = useState<Trip[]>([])
  const [form, setForm] = useState({ category: 'FUEL', amount: '', expenseDate: '', description: '', vehicleId: '', tripId: '', receiptPath: '' })

  const load = async () => {
    setLoading(true)
    try {
      const [expensePage, vehiclePage, tripPage] = await Promise.all([
        api.get<PagedResponse<Expense>>('/api/expenses', { params: { page: pageNumber, size: 10, sort: 'expenseDate,desc', status: status || undefined, category: category || undefined } }),
        api.get<PagedResponse<Vehicle>>('/api/vehicles', { params: { size: 100 } }),
        api.get<PagedResponse<Trip>>('/api/trips', { params: { size: 100 } }),
      ])
      setPage(expensePage.data)
      setVehicles(vehiclePage.data.content)
      setTrips(tripPage.data.content)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, status, category])

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/expenses', {
        ...form,
        amount: Number(form.amount),
        expenseDate: toIso(form.expenseDate),
        vehicleId: form.vehicleId || undefined,
        tripId: form.tripId || undefined,
        receiptPath: form.receiptPath || undefined,
      })
      setOpen(false)
      setForm({ category: 'FUEL', amount: '', expenseDate: '', description: '', vehicleId: '', tripId: '', receiptPath: '' })
      setNotice('Expense submitted for approval')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const approve = async () => {
    if (!decision) return
    try {
      await api.patch(`/api/expenses/${decision.expense.id}/approval`, { approved: decision.approved, reason: reason || undefined })
      setDecision(null)
      setReason('')
      setNotice(decision.approved ? 'Expense approved' : 'Expense rejected')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  return (
    <div className="stack">
      <PageHeader
        title="Expense control"
        subtitle="Capture operational costs, route them for approval and track finance impact."
        actions={<button className="primary" onClick={() => setOpen(true)}><Plus size={16} /> Submit expense</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="metric-strip">
        <div><ReceiptText /><span>Submitted</span><strong>{page?.totalElements ?? 0}</strong></div>
        <div><ReceiptText /><span>Pending approval</span><strong>{page?.content.filter((e) => e.status === 'PENDING').length ?? 0}</strong></div>
        <div><Check /><span>Approved in view</span><strong>{money(page?.content.filter((e) => e.status === 'APPROVED').reduce((sum, e) => sum + Number(e.amount), 0) ?? 0)}</strong></div>
      </div>

      <div className="toolbar">
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPageNumber(0) }}><option value="">All statuses</option><option>PENDING</option><option>APPROVED</option><option>REJECTED</option></select>
        <select value={category} onChange={(e) => { setCategory(e.target.value); setPageNumber(0) }}><option value="">All categories</option>{categories.map((c) => <option key={c}>{c}</option>)}</select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Expense</th><th>Category</th><th>Amount</th><th>Date</th><th>Linked to</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {page?.content.map((expense) => (
                  <tr key={expense.id}>
                    <td><div className="entity"><span className="entity-icon"><ReceiptText size={16} /></span><div><strong>{expense.description}</strong><span>{expense.id.slice(0, 8)}</span></div></div></td>
                    <td>{expense.category.replaceAll('_', ' ')}</td>
                    <td><strong>{money(Number(expense.amount))}</strong></td>
                    <td>{dateTime(expense.expenseDate)}</td>
                    <td>{expense.vehicleId ? vehicles.find((v) => v.id === expense.vehicleId)?.registrationNumber : '—'}<span className="sub">{expense.tripId ? trips.find((t) => t.id === expense.tripId)?.tripNumber : ''}</span></td>
                    <td><Badge value={expense.status} /></td>
                    <td>
                      <div className="row-actions">
                        {canApprove && expense.status === 'PENDING' && <button className="ghost small success" onClick={() => { setDecision({ expense, approved: true }); setReason('') }}><Check size={14} /> Approve</button>}
                        {canApprove && expense.status === 'PENDING' && <button className="ghost small danger" onClick={() => { setDecision({ expense, approved: false }); setReason('') }}><X size={14} /> Reject</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {page && page.content.length === 0 && <div className="empty-inline">No expenses recorded.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={open} title="Submit an expense" onClose={() => setOpen(false)}>
        <form className="stack-sm" onSubmit={submit}>
          <Field label="Category"><select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>{categories.map((c) => <option key={c}>{c}</option>)}</select></Field>
          <Field label="Amount"><input type="number" step="0.01" min="0.01" required value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} /></Field>
          <Field label="Expense date"><input type="datetime-local" required value={form.expenseDate} onChange={(e) => setForm({ ...form, expenseDate: e.target.value })} /></Field>
          <Field label="Description"><textarea rows={2} required value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
          <Field label="Vehicle"><select value={form.vehicleId} onChange={(e) => setForm({ ...form, vehicleId: e.target.value })}><option value="">None</option>{vehicles.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber}</option>)}</select></Field>
          <Field label="Trip"><select value={form.tripId} onChange={(e) => setForm({ ...form, tripId: e.target.value })}><option value="">None</option>{trips.map((t) => <option key={t.id} value={t.id}>{t.tripNumber}</option>)}</select></Field>
          <Field label="Receipt reference"><input value={form.receiptPath} onChange={(e) => setForm({ ...form, receiptPath: e.target.value })} /></Field>
          <button className="primary full" type="submit">Submit for approval</button>
        </form>
      </Modal>

      <Modal open={Boolean(decision)} title={decision?.approved ? 'Approve expense' : 'Reject expense'} onClose={() => setDecision(null)}>
        <div className="stack-sm">
          <div className="alert info">{decision?.expense.description} · {money(Number(decision?.expense.amount || 0))}</div>
          <Field label={decision?.approved ? 'Approval note (optional)' : 'Rejection reason'}><textarea rows={3} value={reason} onChange={(e) => setReason(e.target.value)} /></Field>
          <button className={decision?.approved ? 'primary full' : 'danger full'} onClick={approve}>{decision?.approved ? 'Approve expense' : 'Reject expense'}</button>
        </div>
      </Modal>
    </div>
  )
}
