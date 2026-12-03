import { useEffect, useState } from 'react'
import { CircleDollarSign, FileText, Plus, Trash2 } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import type { Customer, Invoice, InvoiceLine, PagedResponse } from '../types'
import { Badge, Field, Modal, PageHeader, Pagination, Spinner } from '../components/ui'
import { dateOnly, money, number, toIso } from '../lib/format'

interface LineDraft {
  description: string
  quantity: string
  unitPrice: string
}

const emptyLine: LineDraft = { description: '', quantity: '1', unitPrice: '' }

export function InvoicesPage() {
  const [page, setPage] = useState<PagedResponse<Invoice> | null>(null)
  const [customers, setCustomers] = useState<Customer[]>([])
  const [loading, setLoading] = useState(true)
  const [pageNumber, setPageNumber] = useState(0)
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [viewInvoice, setViewInvoice] = useState<Invoice | null>(null)
  const [payInvoice, setPayInvoice] = useState<Invoice | null>(null)
  const [form, setForm] = useState({ customerId: '', issueDate: '', dueDate: '', taxRate: '0.18', notes: '', lines: [emptyLine] })
  const [payment, setPayment] = useState({ amount: '', method: 'BANK_TRANSFER', paidAt: '', reference: '' })

  const load = async () => {
    setLoading(true)
    try {
      const [invoicePage, customerPage] = await Promise.all([
        api.get<PagedResponse<Invoice>>('/api/invoices', { params: { page: pageNumber, size: 10, sort: 'createdAt,desc', status: status || undefined } }),
        api.get<PagedResponse<Customer>>('/api/customers', { params: { size: 100 } }),
      ])
      setPage(invoicePage.data)
      setCustomers(customerPage.data.content)
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [pageNumber, status])

  const subtotal = form.lines.reduce((sum, line) => sum + Number(line.quantity || 0) * Number(line.unitPrice || 0), 0)
  const tax = subtotal * Number(form.taxRate || 0)

  const generate = async (event: React.FormEvent) => {
    event.preventDefault()
    try {
      await api.post('/api/invoices', {
        customerId: form.customerId,
        issueDate: toIso(form.issueDate),
        dueDate: toIso(form.dueDate),
        taxRate: Number(form.taxRate),
        notes: form.notes || undefined,
        lines: form.lines.map((line) => ({ description: line.description, quantity: Number(line.quantity), unitPrice: Number(line.unitPrice) })),
      })
      setCreateOpen(false)
      setNotice('Invoice generated')
      setForm({ customerId: '', issueDate: '', dueDate: '', taxRate: '0.18', notes: '', lines: [emptyLine] })
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const pay = async (event: React.FormEvent) => {
    event.preventDefault()
    if (!payInvoice) return
    try {
      await api.post(`/api/invoices/${payInvoice.id}/payments`, {
        amount: Number(payment.amount),
        method: payment.method,
        paidAt: toIso(payment.paidAt),
        reference: payment.reference || undefined,
      })
      setPayInvoice(null)
      setNotice('Payment recorded')
      await load()
    } catch (err) {
      setError(errorMessage(err))
    }
  }

  const openPay = (invoice: Invoice) => {
    setPayInvoice(invoice)
    setPayment({ amount: String(Number(invoice.totalAmount) - Number(invoice.paidAmount)), method: 'BANK_TRANSFER', paidAt: '', reference: '' })
  }

  return (
    <div className="stack">
      <PageHeader
        title="Invoicing & payments"
        subtitle="Generate customer invoices, track settlement status and record payments."
        actions={<button className="primary" onClick={() => setCreateOpen(true)}><Plus size={16} /> Create invoice</button>}
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <div className="metric-strip">
        <div><FileText /><span>Invoices</span><strong>{page?.totalElements ?? 0}</strong></div>
        <div><CircleDollarSign /><span>Invoiced in view</span><strong>{money(page?.content.reduce((sum, i) => sum + Number(i.totalAmount), 0) ?? 0)}</strong></div>
        <div><CircleDollarSign /><span>Collected in view</span><strong>{money(page?.content.reduce((sum, i) => sum + Number(i.paidAmount), 0) ?? 0)}</strong></div>
      </div>

      <div className="toolbar">
        <select value={status} onChange={(e) => { setStatus(e.target.value); setPageNumber(0) }}><option value="">All statuses</option>{['DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'CANCELLED'].map((s) => <option key={s}>{s}</option>)}</select>
      </div>

      <div className="card table-card">
        {loading ? <Spinner /> : (
          <>
            <table>
              <thead><tr><th>Invoice</th><th>Customer</th><th>Issued</th><th>Due</th><th>Total</th><th>Paid</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {page?.content.map((invoice) => (
                  <tr key={invoice.id}>
                    <td><div className="entity"><span className="entity-icon"><FileText size={16} /></span><div><strong className="mono">{invoice.invoiceNumber}</strong><span>{invoice.lines.length} line items</span></div></div></td>
                    <td>{invoice.customerName}</td>
                    <td>{dateOnly(invoice.issueDate)}</td>
                    <td>{dateOnly(invoice.dueDate)}</td>
                    <td><strong>{money(Number(invoice.totalAmount))}</strong><span className="sub">Tax {money(Number(invoice.taxAmount))}</span></td>
                    <td>{money(Number(invoice.paidAmount))}</td>
                    <td><Badge value={invoice.status} /></td>
                    <td>
                      <div className="row-actions">
                        <button className="ghost small" onClick={() => setViewInvoice(invoice)}>View</button>
                        {invoice.status !== 'PAID' && invoice.status !== 'CANCELLED' && <button className="ghost small success" onClick={() => openPay(invoice)}>Payment</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {page && page.content.length === 0 && <div className="empty-inline">No invoices generated.</div>}
            {page && <Pagination page={page.page} totalPages={page.totalPages} totalElements={page.totalElements} onPage={setPageNumber} />}
          </>
        )}
      </div>

      <Modal open={createOpen} title="Generate invoice" onClose={() => setCreateOpen(false)} width="860px">
        <form className="stack-sm" onSubmit={generate}>
          <div className="form-grid">
            <Field label="Customer"><select required value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })}><option value="">Select customer</option>{customers.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
            <Field label="Issue date"><input type="datetime-local" required value={form.issueDate} onChange={(e) => setForm({ ...form, issueDate: e.target.value })} /></Field>
            <Field label="Due date"><input type="datetime-local" required value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Field>
            <Field label="Tax rate" hint="Decimal, e.g. 0.18 for 18%."><input type="number" step="0.01" min="0" max="1" value={form.taxRate} onChange={(e) => setForm({ ...form, taxRate: e.target.value })} /></Field>
          </div>
          <div className="line-editor">
            <div className="line-head"><span>Description</span><span>Qty</span><span>Unit price</span><span /></div>
            {form.lines.map((line, index) => (
              <div className="line-row" key={index}>
                <input required placeholder="Service description" value={line.description} onChange={(e) => setForm({ ...form, lines: form.lines.map((l, i) => i === index ? { ...l, description: e.target.value } : l) })} />
                <input type="number" step="0.01" min="0.01" required value={line.quantity} onChange={(e) => setForm({ ...form, lines: form.lines.map((l, i) => i === index ? { ...l, quantity: e.target.value } : l) })} />
                <input type="number" step="0.01" min="0.01" required value={line.unitPrice} onChange={(e) => setForm({ ...form, lines: form.lines.map((l, i) => i === index ? { ...l, unitPrice: e.target.value } : l) })} />
                <button type="button" className="icon-ghost danger" disabled={form.lines.length === 1} onClick={() => setForm({ ...form, lines: form.lines.filter((_, i) => i !== index) })}><Trash2 size={15} /></button>
              </div>
            ))}
            <button type="button" className="ghost small" onClick={() => setForm({ ...form, lines: [...form.lines, emptyLine] })}><Plus size={14} /> Add line</button>
          </div>
          <Field label="Notes"><textarea rows={2} value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></Field>
          <div className="invoice-total"><span>Subtotal {money(subtotal)}</span><span>Tax {money(tax)}</span><strong>Total {money(subtotal + tax)}</strong></div>
          <button className="primary full" type="submit">Generate invoice</button>
        </form>
      </Modal>

      <Modal open={Boolean(viewInvoice)} title={`Invoice ${viewInvoice?.invoiceNumber || ''}`} onClose={() => setViewInvoice(null)} width="760px">
        {viewInvoice && (
          <div className="invoice-view">
            <div className="invoice-meta">
              <div><span>Customer</span><strong>{viewInvoice.customerName}</strong></div>
              <div><span>Issued</span><strong>{dateOnly(viewInvoice.issueDate)}</strong></div>
              <div><span>Due</span><strong>{dateOnly(viewInvoice.dueDate)}</strong></div>
              <div><span>Status</span><Badge value={viewInvoice.status} /></div>
            </div>
            <table>
              <thead><tr><th>Description</th><th>Qty</th><th>Unit price</th><th>Total</th></tr></thead>
              <tbody>
                {viewInvoice.lines.map((line: InvoiceLine) => (
                  <tr key={line.id}><td>{line.description}</td><td>{number(line.quantity, 2)}</td><td>{money(Number(line.unitPrice))}</td><td>{money(Number(line.lineTotal))}</td></tr>
                ))}
              </tbody>
            </table>
            <div className="invoice-total"><span>Subtotal {money(Number(viewInvoice.subtotal))}</span><span>Tax {money(Number(viewInvoice.taxAmount))}</span><strong>Total {money(Number(viewInvoice.totalAmount))}</strong></div>
            <div className="invoice-total"><span>Paid {money(Number(viewInvoice.paidAmount))}</span><strong>Balance {money(Number(viewInvoice.totalAmount) - Number(viewInvoice.paidAmount))}</strong></div>
            {viewInvoice.notes && <p className="muted">{viewInvoice.notes}</p>}
          </div>
        )}
      </Modal>

      <Modal open={Boolean(payInvoice)} title={`Record payment · ${payInvoice?.invoiceNumber || ''}`} onClose={() => setPayInvoice(null)}>
        <form className="stack-sm" onSubmit={pay}>
          <Field label="Amount"><input type="number" step="0.01" min="0.01" required value={payment.amount} onChange={(e) => setPayment({ ...payment, amount: e.target.value })} /></Field>
          <Field label="Method"><select value={payment.method} onChange={(e) => setPayment({ ...payment, method: e.target.value })}>{['CASH', 'BANK_TRANSFER', 'CARD', 'CHEQUE', 'ONLINE'].map((m) => <option key={m}>{m}</option>)}</select></Field>
          <Field label="Paid at"><input type="datetime-local" value={payment.paidAt} onChange={(e) => setPayment({ ...payment, paidAt: e.target.value })} /></Field>
          <Field label="Reference"><input value={payment.reference} onChange={(e) => setPayment({ ...payment, reference: e.target.value })} /></Field>
          <button className="primary full" type="submit">Record payment</button>
        </form>
      </Modal>
    </div>
  )
}
