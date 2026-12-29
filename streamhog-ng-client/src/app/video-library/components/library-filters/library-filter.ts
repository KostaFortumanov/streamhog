import { ParamMap } from '@angular/router';
import { Direction, LibraryItemSort, WatchStatusFilter } from '../../../../api';

export interface LibraryFilter {
    watchStatus: WatchStatusFilter;
    genres: string[];
    parentalRatings: string[];
    yearFrom?: number;
    yearTo?: number;
    sort: LibraryItemSort;
    direction: Direction;
}

export function parseLibraryFilter(params: ParamMap): LibraryFilter {
    const year = (key: string) => params.has(key) ? Number(params.get(key)) : undefined;
    return {
        watchStatus: (params.get('watchStatus') as WatchStatusFilter | null) ?? 'ALL',
        genres: params.getAll('genres'),
        parentalRatings: params.getAll('parentalRatings'),
        yearFrom: year('yearFrom'),
        yearTo: year('yearTo'),
        sort: (params.get('sort') as LibraryItemSort | null) ?? 'TITLE',
        direction: (params.get('direction') as Direction | null) ?? 'ASC',
    };
}

export function activeFilterCount(filter: LibraryFilter): number {
    return filter.genres.length + filter.parentalRatings.length
        + (filter.yearFrom != null ? 1 : 0) + (filter.yearTo != null ? 1 : 0)
        + (filter.watchStatus !== 'ALL' ? 1 : 0);
}
