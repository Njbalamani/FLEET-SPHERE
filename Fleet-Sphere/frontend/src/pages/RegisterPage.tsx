import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Activity, ArrowRight, LockKeyhole, Mail, UserRound } from 'lucide-react'
import { api, errorMessage } from '../lib/api'
import { useAuth } from '../context/AuthContext'

export function RegisterPage() {
  const navigate = useNavigate()
  const { login } = useAuth()
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', password: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setError('')
    setLoading(true)
    try {
      await api.post('/api/auth/register', form)
      await login(form.email, form.password)
      navigate('/')
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-hero compact">
        <div className="auth-brand">
          <div className="brand-mark"><Activity size={22} /></div>
          <div><strong>FleetSphere</strong><span>Enterprise Fleet & Logistics</span></div>
        </div>
        <div className="auth-hero-copy">
          <p className="eyebrow">Driver network</p>
          <h1>Join the fleet operations network.</h1>
          <p>Public registration creates a driver account. An operations manager must verify your licence before trip assignment.</p>
        </div>
      </section>
      <section className="auth-panel">
        <form className="auth-card" onSubmit={submit}>
          <p className="eyebrow">Create account</p>
          <h2>Driver registration</h2>
          {error && <div className="alert error">{error}</div>}
          <label className="field">
            <span>Full name</span>
            <div className="input-icon"><UserRound size={17} /><input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
          </label>
          <label className="field">
            <span>Email</span>
            <div className="input-icon"><Mail size={17} /><input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          </label>
          <label className="field">
            <span>Phone</span>
            <input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="+91 90000 00000" />
          </label>
          <label className="field">
            <span>Password</span>
            <div className="input-icon"><LockKeyhole size={17} /><input type="password" minLength={8} required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
          </label>
          <button className="primary full" type="submit" disabled={loading}>
            {loading ? 'Creating account…' : <>Create driver account <ArrowRight size={17} /></>}
          </button>
          <p className="auth-switch">Already registered? <Link to="/login">Sign in</Link></p>
        </form>
      </section>
    </div>
  )
}
