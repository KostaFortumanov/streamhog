import { Component, computed, effect, inject, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { AdminDashboardService, AdminUsersService, RecentWatchPageResponse } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { Select } from '../../../shared/select/select';
import { ActivityFeed } from '../../activity-feed';
import { EVERYONE, PERIODS, readActivityFilters, writeActivityFilters } from '../../activity-filters';
import { RecentlyWatched } from '../../components/recently-watched/recently-watched';
import { WatchTime } from '../../components/watch-time/watch-time';
import { GroupingOption } from '../../models/grouping-option';
import { PeriodOption } from '../../models/period-option';
import { UserOption } from '../../models/user-option';

const PAGE_SIZE = 20;

@Component({
    selector: 'streamhog-dashboard-activity',
    imports: [RecentlyWatched, WatchTime, Loading, Select],
    templateUrl: './activity.html',
    styleUrl: './activity.scss',
})
export class DashboardActivity {
    private dashboardService = inject(AdminDashboardService);
    private usersService = inject(AdminUsersService);
    private feed = inject(ActivityFeed);

    readonly periods = PERIODS;
    private restored = readActivityFilters();

    selectedUser = signal(this.restored.user);
    period = signal(this.restored.period);
    grouping = linkedSignal<PeriodOption, GroupingOption>({
        source: this.period,
        computation: ({ groupings }, previous) => groupings.find(it => it === (previous?.value ?? this.restored.grouping)) ?? groupings[0],
    });
    page = linkedSignal({ source: () => [this.userId(), this.period()], computation: () => 0 });

    private users = rxResource({ stream: () => this.usersService.findUsers() });
    private playbackIds = computed(() => this.feed.activity()?.playbacks.map(it => it.id).join());
    recentlyWatched = rxResource({
        params: () => {
            const playbackIds = this.playbackIds();
            return playbackIds === undefined ? undefined : {
                playbackIds,
                userId: this.userId(),
                period: this.period().value,
                page: this.page(),
            };
        },
        stream: ({ params }) => this.dashboardService.findRecentlyWatched(
            params.userId,
            params.period,
            params.page,
            PAGE_SIZE,
        ),
    });

    userOptions = computed<UserOption[]>(() => [
        EVERYONE,
        ...(this.users.hasValue() ? this.users.value().map(({ id, username }) => ({ id, label: username })) : []),
    ]);
    user = computed(() => {
        const selected = this.selectedUser();
        return this.userOptions().find(it => it.id === selected.id) ?? (this.users.hasValue() ? EVERYONE : selected);
    });
    userId = computed(() => this.user().id);
    shown = linkedSignal<RecentWatchPageResponse | undefined, RecentWatchPageResponse | undefined>({
        source: () => this.recentlyWatched.hasValue() ? this.recentlyWatched.value() : undefined,
        computation: (loaded, previous) => loaded ?? previous?.value,
    });

    constructor() {
        effect(() => writeActivityFilters({ user: this.user(), period: this.period(), grouping: this.grouping() }));
    }
}
