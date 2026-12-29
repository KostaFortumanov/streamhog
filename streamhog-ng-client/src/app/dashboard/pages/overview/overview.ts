import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, signal, untracked } from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { LucideRefreshCw } from '@lucide/angular';
import { interval } from 'rxjs';
import { AdminDashboardService } from '../../../../api';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../../settings/error-message';
import { ConfirmDialog } from '../../../shared/dialogs/confirm-dialog/confirm-dialog';
import { Loading } from '../../../shared/loading/loading';
import { ModalService } from '../../../shared/modal/modal.service';
import { Select } from '../../../shared/select/select';
import { ActivityFeed } from '../../activity-feed';
import { IdleSessions } from '../../components/idle-sessions/idle-sessions';
import { LibraryStatistics } from '../../components/library-statistics/library-statistics';
import { NetworkChart } from '../../components/network-chart/network-chart';
import { NowPlaying } from '../../components/now-playing/now-playing';
import { Storage } from '../../components/storage/storage';
import { SystemUsage } from '../../components/system-usage/system-usage';
import { ChartMode } from '../../models/chart-mode';

const SESSIONS_RELOAD_INTERVAL_MS = 30_000;
const CHARTS_AVERAGED_KEY = 'dashboard-charts-averaged';

const AVERAGED: ChartMode = { averaged: true, label: '30 second average' };
const EVERY_SAMPLE: ChartMode = { averaged: false, label: 'Every 5 seconds' };

@Component({
    selector: 'streamhog-dashboard-overview',
    imports: [
        NowPlaying,
        IdleSessions,
        NetworkChart,
        SystemUsage,
        Storage,
        LibraryStatistics,
        Loading,
        Select,
        LucideRefreshCw,
    ],
    templateUrl: './overview.html',
    styleUrl: './overview.scss',
})
export class DashboardOverview {
    private dashboardService = inject(AdminDashboardService);
    private feed = inject(ActivityFeed);
    private modalService = inject(ModalService);
    private toastService = inject(ToastService);

    chartModes = [AVERAGED, EVERY_SAMPLE];

    chartMode = signal(readChartsAveraged() ? AVERAGED : EVERY_SAMPLE);

    live = this.feed.live;
    activity = this.feed.activity;
    network = this.feed.network;
    system = this.feed.system;

    sessions = rxResource({ stream: () => this.dashboardService.findSessions() });
    storage = rxResource({ stream: () => this.dashboardService.findStorage() });
    library = rxResource({ stream: () => this.dashboardService.findLibraryStatistics() });

    currentSessionId = computed(() => this.sessions.hasValue()
        ? this.sessions.value().find(it => it.current)?.id
        : undefined);
    private playingSessionIds = computed(() => this.activity()?.playbacks.map(it => it.sessionId) ?? []);
    idleSessions = computed(() => {
        const playing = this.playingSessionIds();
        return this.sessions.hasValue() ? this.sessions.value().filter(it => !playing.includes(it.id)) : [];
    });
    networkPoints = computed(() => (this.network()?.samples ?? []).map(({ timeMillis, bitsPerSecond }) => ({
        timeMillis,
        value: bitsPerSecond,
    })));

    constructor() {
        // only playbacks are pushed by the server
        interval(SESSIONS_RELOAD_INTERVAL_MS).pipe(takeUntilDestroyed()).subscribe(() => this.sessions.reload());
        const playingKey = computed(() => this.playingSessionIds().join());
        effect(() => {
            playingKey();
            untracked(() => this.sessions.reload());
        });
    }

    removeSession(id: number, { username, deviceName }: { username: string; deviceName: string }) {
        const ref = this.modalService.open(ConfirmDialog, {
            heading: 'Remove session',
            message: `Log out ${username} on ${deviceName}? Anything playing there stops.`,
            confirmLabel: 'Remove',
        });
        ref.instance.confirmed.subscribe(() => {
            this.dashboardService.deleteSession(id).subscribe({
                next: () => {
                    this.toastService.success(`Removed session of ${username}`);
                    this.sessions.reload();
                },
                error: (error: HttpErrorResponse) => {
                    this.toastService.error(errorMessage(error, 'Failed removing session'));
                    this.sessions.reload();
                },
            });
        });
    }

    selectChartMode(mode: ChartMode) {
        this.chartMode.set(mode);
        writeChartsAveraged(mode.averaged);
    }
}

function readChartsAveraged(): boolean {
    try {
        return localStorage.getItem(CHARTS_AVERAGED_KEY) !== 'false';
    } catch {
        return true;
    }
}

function writeChartsAveraged(averaged: boolean) {
    try {
        localStorage.setItem(CHARTS_AVERAGED_KEY, String(averaged));
    } catch {
    }
}
