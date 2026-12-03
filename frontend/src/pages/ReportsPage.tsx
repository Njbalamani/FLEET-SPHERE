import { useState } from 'react'
import {
  Boxes,
  Download,
  FileSpreadsheet,
  FileText,
  Fuel,
  ReceiptText,
  Route,
  Truck,
  Users,
  Wrench,
} from 'lucide-react'
import { api } from '../lib/api'
import { PageHeader } from '../components/ui'
import { classNames } from '../lib/format'

const reports = [
  { key: 'vehicles', title: 'Vehicle register', description: 'Registration, insurance, status, odometer and category for every vehicle.', icon: Truck },
  { key: 'drivers', title: 'Driver roster', description: 'Licence, verification, availability and performance records.', icon: Users },
  { key: 'trips', title: 'Trip register', description: 'Schedules, dispatch, completion, distance and cancellation records.', icon: Route },
  { key: 'shipments', title: 'Shipment ledger', description: 'Tracking, customers, delivery windows, status and recipients.', icon: Boxes },
  { key: 'expenses', title: 'Expense register', description: 'Approvals, categories, receipts and vehicle/trip allocation.', icon: ReceiptText },
  { key: 'fuel', title: 'Fuel transactions', description: 'Litres, price, totalling, odometer and station records.', icon: Fuel },
  { key: 'maintenance', title: 'Maintenance history', description: 'Service type, cost, vendor, downtime and completion.', icon: Wrench },
  { key: 'invoices', title: 'Invoice register', description: 'Billing, tax, payments, status and customer linkage.', icon: FileText },
]

export function ReportsPage() {
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const download = async (key: string, title: string) => {
    setBusy(key)
    setError('')
    setNotice('')
    try {
      const response = await api.get(`/api/reports/${key}`, { responseType: 'blob' })
      const url = URL.createObjectURL(response.data as Blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = `fleetsphere-${key}-${new Date().toISOString().slice(0, 10)}.csv`
      document.body.appendChild(anchor)
      anchor.click()
      anchor.remove()
      URL.revokeObjectURL(url)
      setNotice(`${title} exported as CSV`)
    } catch {
      setError(`Could not export ${title.toLowerCase()}. Check your role and try again.`)
    } finally {
      setBusy('')
    }
  }

  return (
    <div className="stack">
      <PageHeader
        title="Reports and exports"
        subtitle="Download live operational data as CSV for finance, compliance, audit and planning. Exports respect your current role."
      />
      {error && <div className="alert error" onClick={() => setError('')}>{error}</div>}
      {notice && <div className="alert success" onClick={() => setNotice('')}>{notice}</div>}

      <section className="report-grid">
        {reports.map((report) => (
          <article className="card report-card" key={report.key}>
            <div className="report-icon"><report.icon size={20} /></div>
            <div className="grow">
              <h2>{report.title}</h2>
              <p>{report.description}</p>
            </div>
            <button
              className={classNames('secondary', 'small', busy === report.key && 'loading')}
              disabled={Boolean(busy)}
              onClick={() => void download(report.key, report.title)}
            >
              <Download size={15} /> {busy === report.key ? 'Preparing...' : 'Download CSV'}
            </button>
          </article>
        ))}
      </section>

      <div className="card card-pad report-note">
        <FileSpreadsheet size={18} />
        <div>
          <strong>Need a custom report?</strong>
          <p>Exports include every record in the selected dataset and can be opened in Excel, Sheets or any BI tool.</p>
        </div>
      </div>
    </div>
  )
}
