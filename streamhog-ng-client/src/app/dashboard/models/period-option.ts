import { StatisticsPeriod } from '../../../api';
import { GroupingOption } from './grouping-option';

export interface PeriodOption {
    value: StatisticsPeriod;
    label: string;
    groupings: GroupingOption[];
}
