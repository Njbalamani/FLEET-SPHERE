import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Activity, ArrowRight, LockKeyhole, Mail, ShieldCheck } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { errorMessage } from '../lib/api'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      await login(email, password)
      navigate('/')
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-hero">
        <div className="auth-brand">
          <div className="brand-mark"><Activity size={22} /></div>
          <div><strong>FleetSphere</strong><span>Enterprise Fleet & Logistics</span></div>
        </div>
        <div className="auth-hero-copy">
          <p className="eyebrow">Operational intelligence</p>
          <h1>Every vehicle. Every route. One command center.</h1>
          <p>Run dispatch, driver compliance, fuel efficiency, maintenance, shipments and finance from a single secure platform.</p>
          <div className="auth-proof">
            <div><ShieldCheck size={18} /><span>Role-based access</span></div>
            <div><LockKeyhole size={18} /><span>JWT-secured APIs</span></div>
            <div><Activity size={18} /><span>Live fleet analytics</span></div>
          </div>
        </div>
        <div className="auth-metrics">
          <div><strong>99.4%</strong><span>dispatch accuracy</span></div>
          <div><strong>12.8%</strong><span>fuel savings</span></div>
          <div><strong>24/7</strong><span>fleet visibility</span></div>
        </div>
      </section>
      <section className="auth-panel">
        <form className="auth-card" onSubmit={submit}>
          <p className="eyebrow">Welcome back</p>
          <h2>Sign in to FleetSphere</h2>
          <p className="muted">Use your enterprise account to access the operations workspace.</p>
          {error && <div className="alert error">{error}</div>}
          <label className="field">
            <span>Work email</span>
            <div className="input-icon">
              <Mail size={17} />
              <input value={email} onChange={(event) => setEmail(event.target.value)} type="email" required autoComplete="email" />
            </div>
          </label>
          <label className="field">
            <span>Password</span>
            <div className="input-icon">
              <LockKeyhole size={17} />
              <input value={password} onChange={(event) => setPassword(event.target.value)} type="password" required autoComplete="current-password" />
            </div>
          </label>
          <button className="primary full" type="submit" disabled={loading}>
            {loading ? 'Signing in…' : <>Sign in <ArrowRight size={17} /></>}
          </button>
          <p className="auth-switch">New driver? <Link to="/register">Create a driver account</Link></p>
          <div className="demo-box">
            <strong>Development sign-in</strong>
            <span>Admin: admin@fleetsphere.com · Admin@12345</span>
            <span>Manager: manager@fleetsphere.com · Manager@12345</span>
          </div>
        </form>
      </section>
    </div>
  )
}
