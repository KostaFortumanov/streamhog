import { StatisticsGrouping, WatchStatisticsResponse } from '../../../api';

export type GroupedStatistics = WatchStatisticsResponse & { grouping: StatisticsGrouping };
