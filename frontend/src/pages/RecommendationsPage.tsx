import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api/client';
import DemandClassBadge from '../components/DemandClassBadge';
import StatCard from '../components/StatCard';
import { useApi } from '../components/useApi';
import { formatNumber, modelLabel } from '../labels';

export default function RecommendationsPage() {
  const navigate = useNavigate();
  const [onlyReorder, setOnlyReorder] = useState(false);
  const [query, setQuery] = useState('');
  const { data, error, loading } = useApi(
    () => api.getRecommendations(onlyReorder),
    [onlyReorder],
  );

  const rows = useMemo(() => {
    if (!data) {
      return [];
    }
    const text = query.trim().toLowerCase();
    return data.recommendations.filter(
      (row) =>
        !text ||
        row.productName.toLowerCase().includes(text) ||
        row.uniqCode.toLowerCase().includes(text),
    );
  }, [data, query]);

  return (
    <section>
      <h1>Рекомендації з поповнення запасів</h1>
      {data && (
        <div className="stats">
          <StatCard label="Товарів" value={formatNumber(data.productsTotal)} />
          <StatCard
            label="Потребують замовлення"
            value={formatNumber(data.productsToReorder)}
            hint="залишок на рівні точки перезамовлення або нижче"
          />
          <StatCard
            label="Рівень сервісу"
            value={`${formatNumber(data.serviceLevel * 100)} %`}
            hint="ймовірність не допустити дефіциту"
          />
          <StatCard
            label="Час поставки"
            value={`${formatNumber(data.leadTimeMonths)} міс.`}
            hint={`період перегляду ${formatNumber(data.reviewPeriodMonths)} міс.`}
          />
        </div>
      )}
      <div className="toolbar">
        <input
          type="search"
          placeholder="Пошук за назвою або кодом"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <label className="checkbox">
          <input
            type="checkbox"
            checked={onlyReorder}
            onChange={(event) => setOnlyReorder(event.target.checked)}
          />
          Лише ті, що треба замовити
        </label>
      </div>
      {loading && <p className="muted">Завантаження…</p>}
      {error && <div className="error">{error}</div>}
      {data && !loading && (
        <table className="table">
          <thead>
            <tr>
              <th>Товар</th>
              <th>Клас попиту</th>
              <th>Модель</th>
              <th className="num">Прогноз, шт./міс.</th>
              <th className="num">Залишок</th>
              <th className="num">Страховий запас</th>
              <th className="num">Точка перезамовлення</th>
              <th className="num">Замовити</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr
                key={row.productId}
                className={row.reorderNeeded ? 'row-alert clickable' : 'clickable'}
                onClick={() => navigate(`/products/${row.productId}`)}
              >
                <td>
                  <div>{row.productName}</div>
                  <div className="muted small">{row.uniqCode}</div>
                </td>
                <td>
                  <DemandClassBadge value={row.demandClass} />
                </td>
                <td>{modelLabel(row.model)}</td>
                <td className="num">{formatNumber(row.forecastPerMonth)}</td>
                <td className="num">{formatNumber(row.currentStock)}</td>
                <td className="num">{formatNumber(row.safetyStock)}</td>
                <td className="num">{formatNumber(row.reorderPoint)}</td>
                <td className="num strong">
                  {row.reorderNeeded ? formatNumber(row.orderQuantity) : '—'}
                </td>
              </tr>
            ))}
            {rows.length === 0 && (
              <tr>
                <td colSpan={8} className="muted">
                  Немає товарів за заданими умовами
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </section>
  );
}
