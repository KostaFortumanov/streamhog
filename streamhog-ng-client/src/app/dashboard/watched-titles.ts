import { TitleWatchTimeResponse, WatchTimeBucketResponse } from '../../api';
import { ColoredTitle } from './models/colored-title';

const TITLE_COLORS = [
    '#3987e5', '#d95926', '#199e70', '#c98500', '#d55181', '#c66ef6',
    '#0e90a9', '#866afa', '#f64fbe', '#84880e', '#a47bbd', '#2dba3a',
];

export const OTHER_TITLES_ID = 'other';
export const SMALL_TITLE_MINUTES = 5;
const OTHER_TITLES_COLOR = '#7d8590';

/** Titles too short to see in the chart. A single one isn't grouped, and neither are all of them. */
export function findSmallTitles(titles: TitleWatchTimeResponse[]): TitleWatchTimeResponse[] {
    const small = titles.filter(it => it.watchedMillis < SMALL_TITLE_MINUTES * 60_000);
    return small.length > 1 && small.length < titles.length ? small : [];
}

export function combineTitles(titles: TitleWatchTimeResponse[]): ColoredTitle {
    return {
        id: OTHER_TITLES_ID,
        title: 'Other',
        watchedMillis: titles.reduce((sum, it) => sum + it.watchedMillis, 0),
        color: OTHER_TITLES_COLOR,
    };
}

export function combineInTimeline(
    timeline: WatchTimeBucketResponse[],
    combined: TitleWatchTimeResponse[],
): WatchTimeBucketResponse[] {
    const ids = new Set(combined.map(it => it.id));
    return timeline.map(bucket => {
        const titles = bucket.titles.filter(it => !ids.has(it.titleId));
        const watchedMillis = bucket.titles
            .filter(it => ids.has(it.titleId))
            .reduce((sum, it) => sum + it.watchedMillis, 0);
        return watchedMillis
            ? { ...bucket, titles: [...titles, { titleId: OTHER_TITLES_ID, watchedMillis }] }
            : bucket;
    });
}

export function colorTitles(titles: TitleWatchTimeResponse[]): ColoredTitle[] {
    return titles.map((title, index) => ({ ...title, color: TITLE_COLORS[index % TITLE_COLORS.length] }));
}
