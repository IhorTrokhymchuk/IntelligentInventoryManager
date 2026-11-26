import { Navigate, Route, Routes } from 'react-router-dom';
import { tokenStorage } from './api/client';
import Layout from './components/Layout';
import AccuracyPage from './pages/AccuracyPage';
import LoginPage from './pages/LoginPage';
import ProductPage from './pages/ProductPage';
import RecommendationsPage from './pages/RecommendationsPage';

function RequireAuth({ children }: { children: JSX.Element }) {
  return tokenStorage.get() ? children : <Navigate to="/login" replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        element={
          <RequireAuth>
            <Layout />
          </RequireAuth>
        }
      >
        <Route path="/" element={<RecommendationsPage />} />
        <Route path="/products/:productId" element={<ProductPage />} />
        <Route path="/accuracy" element={<AccuracyPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
