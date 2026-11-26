import type { EvaluationReport, ProductForecast, ReplenishmentResponse } from '../api/types';

export const recommendations: ReplenishmentResponse = {
  leadTimeMonths: 0.5,
  reviewPeriodMonths: 1,
  serviceLevel: 0.95,
  productsTotal: 2,
  productsToReorder: 1,
  recommendations: [
    {
      productId: 1,
      productName: 'Фільтр масляний DEMO-0001',
      uniqCode: 'DEMO-0001',
      currentStock: 3,
      demandClass: 'SMOOTH',
      model: 'SES',
      alpha: 0.2,
      forecastPerMonth: 10,
      mase: 0.85,
      safetyStock: 4,
      reorderPoint: 9,
      targetLevel: 19,
      orderQuantity: 16,
      reorderNeeded: true,
    },
    {
      productId: 2,
      productName: 'Датчик ABS DEMO-0020',
      uniqCode: 'DEMO-0020',
      currentStock: 6,
      demandClass: 'INTERMITTENT',
      model: 'SBA',
      alpha: 0.1,
      forecastPerMonth: 0.6,
      mase: 0.95,
      safetyStock: 2,
      reorderPoint: 3,
      targetLevel: 4,
      orderQuantity: 0,
      reorderNeeded: false,
    },
  ],
};

export const forecast: ProductForecast = {
  productId: 2,
  productName: 'Датчик ABS DEMO-0020',
  uniqCode: 'DEMO-0020',
  demandClass: 'INTERMITTENT',
  adi: 2.4,
  cv2: 0.17,
  model: 'SBA',
  alpha: 0.1,
  mae: 0.9,
  mase: 0.95,
  candidatesEvaluated: 16,
  validationPeriods: 12,
  history: [
    { period: '2026-08', value: 0 },
    { period: '2026-09', value: 2 },
    { period: '2026-10', value: 1 },
  ],
  forecast: [
    { period: '2026-11', value: 0.6 },
    { period: '2026-12', value: 0.6 },
  ],
};

export const accuracy: EvaluationReport = {
  productsEvaluated: 50,
  testPeriods: 6,
  adaptiveBetterThanSes: 28,
  overall: [
    { method: 'ADAPTIVE', mae: 3.31, mase: 0.906, bias: -0.12 },
    { method: 'SES_0.2', mae: 3.41, mase: 0.907, bias: 0.09 },
    { method: 'NAIVE', mae: 4.1, mase: 1.004, bias: 0.18 },
  ],
  byClass: [
    {
      demandClass: 'SMOOTH',
      products: 13,
      scores: [
        { method: 'ADAPTIVE', mae: 5.47, mase: 0.86, bias: 0.11 },
        { method: 'SES_0.2', mae: 5.7, mase: 0.88, bias: 0.24 },
        { method: 'NAIVE', mae: 6.53, mase: 0.94, bias: 0.27 },
      ],
    },
  ],
};
