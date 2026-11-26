import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { tokenStorage } from '../api/client';

export default function Layout() {
  const navigate = useNavigate();

  const logout = () => {
    tokenStorage.clear();
    navigate('/login', { replace: true });
  };

  return (
    <div className="app">
      <header className="app-header">
        <div className="brand">
          <span className="brand-name">Inventory Manager</span>
          <span className="brand-sub">прогнозування та поповнення запасів</span>
        </div>
        <nav className="nav">
          <NavLink to="/" end>
            Рекомендації
          </NavLink>
          <NavLink to="/accuracy">Точність прогнозу</NavLink>
        </nav>
        <button type="button" className="button-secondary" onClick={logout}>
          Вийти
        </button>
      </header>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
