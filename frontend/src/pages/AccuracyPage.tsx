import { api } from '../api/client';
import type { MethodScore } from '../api/types';
import DemandClassBadge from '../components/DemandClassBadge';
import StatCard from '../components/StatCard';
import { useApi } from '../components/useApi';
import { formatNumber, modelLabel } from '../labels';

function ScoreRows({ scores }: { scores: MethodScore[] }) {
  return (
    <>
      {scores.map((score) => (
        <tr key={score.method}>
          <td>{modelLabel(score.method)}</td>
          <td className="num">{formatNumber(score.mae)}</td>
          <td className="num">{formatNumber(score.mase)}</td>
          <td className="num">{formatNumber(score.bias)}</td>
        </tr>
      ))}
    </>
  );
}

export default function AccuracyPage() {
  const { data, error, loading } = useApi(() => api.getAccuracy(), []);

  return (
    <section>
      <h1>Точність прогнозування</h1>
      <p className="muted">
        Оцінювання на історичних даних: останні місяці приховуються, і для кожного з них прогноз
        будується лише за попередніми даними (rolling origin).
      </p>
      {loading && <p className="muted">Завантаження…</p>}
      {error && <div className="error">{error}</div>}
      {data && !loading && (
        <>
          <div className="stats">
            <StatCard label="Товарів оцінено" value={formatNumber(data.productsEvaluated)} />
            <StatCard label="Тестових місяців" value={formatNumber(data.testPeriods)} />
            <StatCard
              label="Адаптивний вибір точніший за SES"
              value={`${formatNumber(data.adaptiveBetterThanSes)} з ${formatNumber(data.productsEvaluated)}`}
              hint="кількість товарів з меншим MASE"
            />
          </div>
          <h2>Загалом</h2>
          <table className="table">
            <thead>
              <tr>
                <th>Метод</th>
                <th className="num">MAE</th>
                <th className="num">MASE</th>
                <th className="num">Зміщення</th>
              </tr>
            </thead>
            <tbody>
              <ScoreRows scores={data.overall} />
            </tbody>
          </table>
          {data.byClass.map((classScore) => (
            <div key={classScore.demandClass}>
              <h2>
                <DemandClassBadge value={classScore.demandClass} /> — {classScore.products} тов.
              </h2>
              <table className="table">
                <thead>
                  <tr>
                    <th>Метод</th>
                    <th className="num">MAE</th>
                    <th className="num">MASE</th>
                    <th className="num">Зміщення</th>
                  </tr>
                </thead>
                <tbody>
                  <ScoreRows scores={classScore.scores} />
                </tbody>
              </table>
            </div>
          ))}
        </>
      )}
    </section>
  );
}
