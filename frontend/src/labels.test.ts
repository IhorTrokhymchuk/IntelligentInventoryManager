import { describe, expect, it } from 'vitest';
import { formatNumber, formatPeriod, modelLabel } from './labels';

describe('labels', () => {
  it('translates model names', () => {
    expect(modelLabel('SMA_3')).toBe('Ковзне середнє (3 міс.)');
    expect(modelLabel('CROSTON')).toBe('Метод Кростона');
    expect(modelLabel('UNKNOWN')).toBe('UNKNOWN');
  });

  it('formats periods and numbers', () => {
    expect(formatPeriod('2026-03')).toBe('03.2026');
    expect(formatNumber(null)).toBe('—');
    expect(formatNumber(2.5)).toBe('2,5');
  });
});
