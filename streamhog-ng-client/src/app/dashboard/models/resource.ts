import { UsagePoint } from './usage-point';

export interface Resource {
    id: string;
    name: string;
    points: UsagePoint[];
    max: number;
    format: (value: number) => string;
    details: { label: string; value: string }[];
}
