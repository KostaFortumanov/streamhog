import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { map } from 'rxjs';
import { AdminDashboardService, StatisticsGrouping, StatisticsPeriod, TitleWatchTimeResponse } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { GroupedStatistics } from '../../models/grouped-statistics';
import { WatchTimePipe } from '../../watch-time-pipe';
import {
    colorTitles,
    combineInTimeline,
    combineTitles,
    findSmallTitles,
    OTHER_TITLES_ID,
    SMALL_TITLE_MINUTES,
} from '../../watched-titles';
import { WatchTimeChart } from '../watch-time-chart/watch-time-chart';

@Component({
    selector: 'streamhog-watch-time',
    imports: [Loading, RouterLink, WatchTimeChart, WatchTimePipe],
    templateUrl: './watch-time.html',
    styleUrl: './watch-time.scss',
})
export class WatchTime {
    private dashboardService = inject(AdminDashboardService);

    readonly otherTitlesId = OTHER_TITLES_ID;
    readonly smallTitleMinutes = SMALL_TITLE_MINUTES;

    userId = input<number>();
    period = input.required<StatisticsPeriod>();
    grouping = input.required<StatisticsGrouping>();

    hoveredId = signal<string | undefined>(undefined);
    lockedId = signal<string | undefined>(undefined);
    highlightedId = computed(() => this.hoveredId() ?? this.lockedId());

    statistics = rxResource({
        params: () => ({ period: this.period(), grouping: this.grouping(), userId: this.userId() }),
        stream: ({ params }) => this.dashboardService
            .findWatchStatistics(params.period, params.grouping, params.userId)
            .pipe(map(statistics => ({ ...statistics, grouping: params.grouping }))),
    });

    shown = linkedSignal<GroupedStatistics | undefined, GroupedStatistics | undefined>({
        source: () => this.statistics.hasValue() ? this.statistics.value() : undefined,
        computation: (loaded, previous) => loaded ?? previous?.value,
    });
    private smallTitles = computed(() => findSmallTitles(this.shown()?.titles ?? []));
    otherTitles = computed(() => this.smallTitles().map(title => ({ ...title, link: this.link(title) })));
    timeline = computed(() => combineInTimeline(this.shown()?.timeline ?? [], this.smallTitles()));
    titles = computed(() => {
        const { titles = [], watchedMillis = 0 } = this.shown() ?? {};
        const small = this.smallTitles();
        const colored = colorTitles(titles.filter(it => !small.includes(it)));
        const all = small.length ? [...colored, combineTitles(small)] : colored;
        const highest = Math.max(...all.map(it => it.watchedMillis)) || 1;
        return all.map(title => ({
            ...title,
            link: this.link(title),
            percent: title.watchedMillis / highest * 100,
            share: this.share(title.watchedMillis, watchedMillis),
        }));
    });
    users = computed(() => {
        const users = this.shown()?.users ?? [];
        const highest = users[0]?.watchedMillis || 1;
        return users.map(user => ({ ...user, percent: user.watchedMillis / highest * 100 }));
    });

    protected hoverTitle({ pointerType }: PointerEvent, id?: string) {
        if (pointerType === 'mouse') {
            this.hoveredId.set(id);
        }
    }

    protected toggleLock({ target }: Event, id: string) {
        if (!(target as Element).closest('a, details')) {
            this.lockedId.update(it => it === id ? undefined : id);
        }
    }

    private link({ mediaItemId, tvShowId }: TitleWatchTimeResponse) {
        return tvShowId == null ? ['/media', mediaItemId] : ['/tv_show', tvShowId];
    }

    private share(part: number, total: number) {
        const percent = Math.round(part / total * 100);
        return percent < 1 ? '< 1%' : `${percent}%`;
    }
}
