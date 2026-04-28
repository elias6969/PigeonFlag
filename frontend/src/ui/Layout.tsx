import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'

export function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <div className="app-shell">
      <header className="app-header">
        <NavLink to="/" className="logo">
          <span className="logo-mark">PF</span>
          <span>PigeonFlag</span>
        </NavLink>
        <nav>
          <NavLink to="/" end>Projects</NavLink>
          <NavLink to="/playground">Playground</NavLink>
        </nav>
        <div className="user-chip">
          <span className="muted">{user?.email}</span>
          <button onClick={() => { logout(); navigate('/login') }} className="ghost">Sign out</button>
        </div>
      </header>
      <main className="app-main">
        <Outlet />
      </main>
    </div>
  )
}
