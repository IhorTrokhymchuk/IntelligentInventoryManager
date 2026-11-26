import { Link, useParams } from 'react-router-dom';
import {
  Bar,
  CartesianGrid,
  ComposedChart,
  Legend,
  Line,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { api } from '../api/client';
import type { ProductForecast } from '../api/types';
import DemandClassBadge from '../components/DemandClassBadge';
import StatCard from '../components/StatCard';
import { useApi } from '../components/useApi';
import { demandClassDescriptions, demandClassLabels, formatNumber, formatPeriod, modelLabel } from '../labels';

interface ChartPoint {
  period: string;
  actual?: number;
  forecast?: number;
}

export function toChartData(forecast: ProductForecast): ChartPoint[] {
  const history: ChartPoint[] = forecast.history.map((point) => ({
    period: formatPeriod(point.period),
    actual: point.value,
  }));
  const future: ChartPoint[] = forecast.forecast.map((point) => ({
    period: formatPeriod(point.period),
    forecast: point.value,
  }));
  if (history.length > 0 && future.length > 0) {
    history[history.length - 1].forecast = future[0].forecast;
  }
  return [...history, ...future];
}

export function explanation(forecast: ProductForecast): string {
  const alpha = forecast.alpha !== null ? ` з параметром α = ${formatNumber(forecast.alpha)}` : '';
  const validation =
    forecast.validationPeriods > 0
      ? `Серед ${forecast.candidatesEvaluated} моделей-кандидатів найменшу середню абсолютну ` +
        `помилку на останніх ${forecast.validationPeriods} місяцях показала модель ` +
        `«${modelLabel(forecast.model)}»${alpha}.`
      : `Історії недостатньо для перевірки моделей, тому застосовано модель ` +
        `«${modelLabel(forecast.model)}»${alpha} за замовчуванням.`;
  return (
    `Попит класифіковано як «${demandClassLabels[forecast.demandClass]}» ` +
    `(${demandClassDescriptions[forecast.demandClass]}; ADI = ${formatNumber(forecast.adi)}, ` +
    `CV² = ${formatNumber(forecast.cv2)}). ${validation}`
  );
}

export default function ProductPage() {
  const { productId } = useParams();
  const id = Number(productId);
  const { data, error, loading } = useApi(() => api.getForecast(id), [id]);

  return (
    <section>
      <Link to="/" className="back-link">
        ← До рекомендацій
      </Link>
      {loading && <p className="muted">Завантаження…</p>}
      {error && <div className="error">{error}</div>}
      {data && !loading && (
        <>
          <h1>{data.productName}</h1>
          <p className="muted">
            Код {data.uniqCode} · <DemandClassBadge value={data.demandClass} />
          </p>
          <div className="stats">
            <StatCard
              label="Прогноз на місяць"
              value={`${formatNumber(data.forecast[0]?.value)} шт.`}
              hint={`горизонт ${data.forecast.length} міс.`}
            />
            <StatCard label="Модель" value={modelLabel(data.model)} />
            <StatCard
              label="MAE"
              value={formatNumber(data.mae)}
              hint="середня абсолютна помилка, шт."
            />
            <StatCard
              label="MASE"
              value={formatNumber(data.mase)}
              hint="менше 1 — точніше за наївний прогноз"
            />
          </div>
          <p className="explanation">{explanation(data)}</p>
          <div className="chart">
            <ResponsiveContainer width="100%" height={360}>
              <ComposedChart data={toChartData(data)}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="period" />
                <YAxis allowDecimals={false} />
                <Tooltip />
                <Legend />
                <Bar dataKey="actual" name="Фактичний попит" fill="#4c78a8" />
                <Line
                  dataKey="forecast"
                  name="Прогноз"
                  stroke="#e45756"
                  strokeWidth={3}
                  strokeDasharray="6 4"
                  dot={{ r: 4 }}
                  connectNulls
                />
              </ComposedChart>
            </ResponsiveContainer>
          </div>
        </>
      )}
    </section>
  );
}
