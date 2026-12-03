import type { ReactNode } from 'react'
import { X } from 'lucide-react'
import { classNames } from '../lib/format'

export function Badge({ value }: { value?: string | null }) {
  const tone = (value || '').toLowerCase()
  const className =
    tone.includes('available') || tone.includes('active') || tone.includes('verified') ||
    tone.includes('completed') || tone.includes('approved') || tone.includes('delivered') ||
    tone.includes('paid') || tone.includes('resolved')
      ? 'badge success'
      : tone.includes('pending') || tone.includes('requested') || tone.includes('scheduled') ||
        tone.includes('partial') || tone.includes('issued') || tone.includes('in_transit') ||
        tone.includes('in_progress') || tone.includes('assigned') || tone.includes('out_for')
        ? 'badge warning'
        : tone.includes('rejected') || tone.includes('cancelled') || tone.includes('delayed') ||
          tone.includes('overdue') || tone.includes('critical') || tone.includes('suspended') ||
          tone.includes('out_of_service')
          ? 'badge danger'
          : 'badge neutral'
  return <span className={className}>{value?.replaceAll('_', ' ') || '—'}</span>
}

export function PageHeader({ title, subtitle, actions }: { title: string; subtitle?: string; actions?: ReactNode }) {
  return (
    <div className="page-header">
      <div>
        <p className="eyebrow">FleetSphere operations</p>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  )
}

export function Modal({
  open,
  title,
  onClose,
  children,
  width = '620px',
}: {
  open: boolean
  title: string
  onClose: () => void
  children: ReactNode
  width?: string
}) {
  if (!open) return null
  return (
    <div className="modal-backdrop" onMouseDown={onClose}>
      <div className="modal" style={{ maxWidth: width }} onMouseDown={(event) => event.stopPropagation()}>
        <div className="modal-header">
          <h2>{title}</h2>
          <button className="icon-button" type="button" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>
        <div className="modal-body">{children}</div>
      </div>
    </div>
  )
}

export function StatCard({
  label,
  value,
  hint,
  icon,
  tone,
}: {
  label: string
  value: string
  hint?: string
  icon: ReactNode
  tone?: string
}) {
  return (
    <div className={classNames('stat-card', tone)}>
      <div className="stat-icon">{icon}</div>
      <div>
        <p>{label}</p>
        <h3>{value}</h3>
        {hint && <span>{hint}</span>}
      </div>
    </div>
  )
}

export function EmptyState({ title, message }: { title: string; message: string }) {
  return (
    <div className="empty-state">
      <div className="empty-orb" />
      <h3>{title}</h3>
      <p>{message}</p>
    </div>
  )
}

export function Spinner({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="spinner-wrap">
      <div className="spinner" />
      <span>{label}</span>
    </div>
  )
}

export function Field({ label, children, hint }: { label: string; children: ReactNode; hint?: string }) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
      {hint && <small>{hint}</small>}
    </label>
  )
}

export function Pagination({
  page,
  totalPages,
  totalElements,
  onPage,
}: {
  page: number
  totalPages: number
  totalElements: number
  onPage: (page: number) => void
}) {
  return (
    <div className="pagination">
      <span>{totalElements} records</span>
      <div>
        <button className="ghost small" disabled={page <= 0} onClick={() => onPage(page - 1)}>
          Previous
        </button>
        <span className="page-pill">
          {totalPages === 0 ? 0 : page + 1} / {totalPages}
        </span>
        <button className="ghost small" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>
          Next
        </button>
      </div>
    </div>
  )
}
