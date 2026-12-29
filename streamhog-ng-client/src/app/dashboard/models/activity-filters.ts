import { GroupingOption } from './grouping-option';
import { PeriodOption } from './period-option';
import { UserOption } from './user-option';

export interface ActivityFilters {
    user: UserOption;
    period: PeriodOption;
    grouping: GroupingOption;
}
