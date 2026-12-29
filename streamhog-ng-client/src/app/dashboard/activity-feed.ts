import { inject, Injectable, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, repeat, retry, switchMap, timer } from 'rxjs';
import { webSocket } from 'rxjs/webSocket';
import {
    ActivePlaybackResponse,
    AdminDashboardService,
    LiveMessage,
    NetworkUsageResponse,
    SystemUsageResponse,
} from '../../api';
import { Activity } from './models/activity';

const LIVE_PATH = '/api/admin/dashboard/activity/live';
const RECONNECT_DELAY_MS = 5000;
const POLL_INTERVAL_MS = 10_000;

@Injectable()
export class ActivityFeed {
    private dashboardService = inject(AdminDashboardService);

    private readonly connected = signal(false);
    private readonly currentActivity = signal<Activity | undefined>(undefined);
    private readonly currentNetwork = signal<NetworkUsageResponse | undefined>(undefined);
    private readonly currentSystem = signal<SystemUsageResponse | undefined>(undefined);
    readonly live = this.connected.asReadonly();
    readonly activity = this.currentActivity.asReadonly();
    readonly network = this.currentNetwork.asReadonly();
    readonly system = this.currentSystem.asReadonly();

    constructor() {
        const url = new URL(LIVE_PATH, location.href);
        url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:';

        webSocket<LiveMessage>({
            url: url.href,
            openObserver: { next: () => this.connected.set(true) },
            closeObserver: { next: () => this.connected.set(false) },
        }).pipe(
            retry({ delay: RECONNECT_DELAY_MS }),
            repeat({ delay: RECONNECT_DELAY_MS }),
            takeUntilDestroyed(),
        ).subscribe(({ activity, network, system }) => {
            if (activity) {
                this.updateActivity(activity);
            }
            if (network) {
                this.currentNetwork.update(usage => usage && this.addSample(usage, network));
            }
            if (system) {
                this.currentSystem.update(usage => usage && this.addSample(usage, system));
            }
        });

        const connected$ = toObservable(this.connected);

        connected$.pipe(
            switchMap(connected => connected ? EMPTY : timer(0, POLL_INTERVAL_MS)),
            switchMap(() => this.dashboardService.findActivity().pipe(catchError(() => EMPTY))),
            takeUntilDestroyed(),
        ).subscribe(playbacks => this.updateActivity(playbacks));

        const historyTimer$ = connected$.pipe(
            switchMap(connected => connected ? timer(0) : timer(0, POLL_INTERVAL_MS)),
        );
        historyTimer$.pipe(
            switchMap(() => this.dashboardService.findNetworkUsage().pipe(catchError(() => EMPTY))),
            takeUntilDestroyed(),
        ).subscribe(usage => this.currentNetwork.set(usage));
        historyTimer$.pipe(
            switchMap(() => this.dashboardService.findSystemUsage().pipe(catchError(() => EMPTY))),
            takeUntilDestroyed(),
        ).subscribe(usage => this.currentSystem.set(usage));
    }

    private updateActivity(playbacks: ActivePlaybackResponse[]) {
        this.currentActivity.set({ playbacks, receivedAt: Date.now() });
    }

    private addSample<T extends { timeMillis: number }>(usage: { historyMillis: number; samples: T[] }, sample: T) {
        const oldest = sample.timeMillis - usage.historyMillis;
        return {
            ...usage,
            samples: [
                ...usage.samples.filter(it => it.timeMillis < sample.timeMillis && it.timeMillis >= oldest),
                sample,
            ],
        };
    }
}
