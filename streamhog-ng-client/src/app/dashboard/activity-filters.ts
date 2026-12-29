import { ActivityFilters } from './models/activity-filters';
import { GroupingOption } from './models/grouping-option';
import { PeriodOption } from './models/period-option';
import { UserOption } from './models/user-option';

const DAY: GroupingOption = { value: 'DAY', label: 'Day' };
const WEEK: GroupingOption = { value: 'WEEK', label: 'Week' };
const MONTH: GroupingOption = { value: 'MONTH', label: 'Month' };

export const PERIODS: PeriodOption[] = [
    { value: 'WEEK', label: 'Last 7 days', groupings: [DAY] },
    { value: 'MONTH', label: 'Last 30 days', groupings: [DAY, WEEK] },
    { value: 'QUARTER', label: 'Last 90 days', groupings: [DAY, WEEK, MONTH] },
    { value: 'YEAR', label: 'Last 12 months', groupings: [MONTH, WEEK, DAY] },
    { value: 'ALL', label: 'All time', groupings: [MONTH, WEEK] },
];
export const DEFAULT_PERIOD = PERIODS[1];

export const EVERYONE: UserOption = { label: 'Everyone' };

const FILTERS_KEY = 'dashboard-activity-filters';

export function readActivityFilters(): ActivityFilters {
    const stored = readStored();
    const period = PERIODS.find(it => it.value === stored.period) ?? DEFAULT_PERIOD;
    const { userId, username } = stored;
    return {
        user: typeof userId === 'number' && typeof username === 'string' ? { id: userId, label: username } : EVERYONE,
        period,
        grouping: period.groupings.find(it => it.value === stored.grouping) ?? period.groupings[0],
    };
}

export function writeActivityFilters({ user, period, grouping }: ActivityFilters) {
    try {
        localStorage.setItem(FILTERS_KEY, JSON.stringify({
            ...(user.id === undefined ? {} : { userId: user.id, username: user.label }),
            period: period.value,
            grouping: grouping.value,
        }));
    } catch {
    }
}

function readStored(): { userId?: unknown; username?: unknown; period?: unknown; grouping?: unknown } {
    try {
        return JSON.parse(localStorage.getItem(FILTERS_KEY) ?? '{}') ?? {};
    } catch {
        return {};
    }
}
