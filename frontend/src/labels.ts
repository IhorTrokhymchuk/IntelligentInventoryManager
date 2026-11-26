import type { DemandClass } from './api/types';

export const demandClassLabels: Record<DemandClass, string> = {
  SMOOTH: 'Регулярний',
  ERRATIC: 'Нестабільний',
  INTERMITTENT: 'Переривчастий',
  LUMPY: 'Нерегулярний',
};

export const demandClassDescriptions: Record<DemandClass, string> = {
  SMOOTH: 'попит щомісяця, обсяги стабільні',
  ERRATIC: 'попит щомісяця, обсяги сильно коливаються',
  INTERMITTENT: 'попит не щомісяця, обсяги стабільні',
  LUMPY: 'попит не щомісяця, обсяги сильно коливаються',
};

export function modelLabel(model: string): string {
  if (model.startsWith('SMA_')) {
    return `Ковзне середнє (${model.substring(4)} міс.)`;
  }
  switch (model) {
    case 'SES':
      return 'Просте експоненційне згладжування (SES)';
    case 'CROSTON':
      return 'Метод Кростона';
    case 'SBA':
      return 'Метод Синтетоса–Бойлана (SBA)';
    case 'NAIVE':
      return 'Наївний прогноз';
    case 'ADAPTIVE':
      return 'Адаптивний вибір моделі';
    case 'SES_0.2':
      return 'SES (α = 0,2) для всіх товарів';
    default:
      return model;
  }
}

const numberFormat = new Intl.NumberFormat('uk-UA', { maximumFractionDigits: 2 });

export function formatNumber(value: number | null | undefined): string {
  return value === null || value === undefined ? '—' : numberFormat.format(value);
}

export function formatPeriod(period: string): string {
  const [year, month] = period.split('-');
  return `${month}.${year}`;
}
