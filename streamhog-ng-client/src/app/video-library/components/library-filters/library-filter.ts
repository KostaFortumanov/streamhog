import { ParamMap } from '@angular/router';

export type WatchStatus = 'ALL' | 'UNWATCHED' | 'IN_PROGRESS' | 'WATCHED';
export type SortField = 'TITLE' | 'RELEASE_DATE' | 'DATE_ADDED' | 'RATING' | 'RUNTIME';
export type SortDirection = 'ASC' | 'DESC';

export interface LibraryFilter {
    watchStatus: WatchStatus;
    genres: string[];
    parentalRatings: string[];
    yearFrom?: number;
    yearTo?: number;
    sort: SortField;
    direction: SortDirection;
}

export function parseLibraryFilter(params: ParamMap): LibraryFilter {
    const year = (key: string) => params.has(key) ? Number(params.get(key)) : undefined;
    return {
        watchStatus: (params.get('watchStatus') as WatchStatus | null) ?? 'ALL',
        genres: params.getAll('genres'),
        parentalRatings: params.getAll('parentalRatings'),
        yearFrom: year('yearFrom'),
        yearTo: year('yearTo'),
        sort: (params.get('sort') as SortField | null) ?? 'TITLE',
        direction: (params.get('direction') as SortDirection | null) ?? 'ASC',
    };
}

export function activeFilterCount(filter: LibraryFilter): number {
    return filter.genres.length + filter.parentalRatings.length
        + (filter.yearFrom != null ? 1 : 0) + (filter.yearTo != null ? 1 : 0)
        + (filter.watchStatus !== 'ALL' ? 1 : 0);
}
