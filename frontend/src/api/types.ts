export type DemandClass = 'SMOOTH' | 'ERRATIC' | 'INTERMITTENT' | 'LUMPY';

export interface ForecastPeriod {
  period: string;
  value: number;
}

export interface ProductForecast {
  productId: number;
  productName: string;
  uniqCode: string;
  demandClass: DemandClass;
  adi: number;
  cv2: number;
  model: string;
  alpha: number | null;
  mae: number | null;
  mase: number | null;
  candidatesEvaluated: number;
  validationPeriods: number;
  history: ForecastPeriod[];
  forecast: ForecastPeriod[];
}

export interface Recommendation {
  productId: number;
  productName: string;
  uniqCode: string;
  currentStock: number;
  demandClass: DemandClass;
  model: string;
  alpha: number | null;
  forecastPerMonth: number;
  mase: number | null;
  safetyStock: number;
  reorderPoint: number;
  targetLevel: number;
  orderQuantity: number;
  reorderNeeded: boolean;
}

export interface ReplenishmentResponse {
  leadTimeMonths: number;
  reviewPeriodMonths: number;
  serviceLevel: number;
  productsTotal: number;
  productsToReorder: number;
  recommendations: Recommendation[];
}

export interface MethodScore {
  method: string;
  mae: number;
  mase: number;
  bias: number;
}

export interface ClassScore {
  demandClass: DemandClass;
  products: number;
  scores: MethodScore[];
}

export interface EvaluationReport {
  productsEvaluated: number;
  testPeriods: number;
  adaptiveBetterThanSes: number;
  overall: MethodScore[];
  byClass: ClassScore[];
}
