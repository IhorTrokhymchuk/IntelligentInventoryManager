import type { DemandClass } from '../api/types';
import { demandClassLabels } from '../labels';

export default function DemandClassBadge({ value }: { value: DemandClass }) {
  return <span className={`badge badge-${value.toLowerCase()}`}>{demandClassLabels[value]}</span>;
}
