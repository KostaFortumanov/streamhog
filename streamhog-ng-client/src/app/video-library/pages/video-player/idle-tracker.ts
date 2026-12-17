import { ClientSettingsResponse } from '../../../../api';

const MAX_TICK_MILLIS = 2000;

export class IdleTracker {

    private playingMillis = 0;
    private autoAdvancedEpisodes = 0;
    private lastTick?: number;

    constructor(private readonly settings: () => ClientSettingsResponse | undefined) {
    }

    onInteraction() {
        this.playingMillis = 0;
        this.autoAdvancedEpisodes = 0;
        this.lastTick = undefined;
    }

    onPlayingTick(): boolean {
        const now = performance.now();
        if (this.lastTick !== undefined && now - this.lastTick <= MAX_TICK_MILLIS) {
            this.playingMillis += now - this.lastTick;
        }
        this.lastTick = now;

        const settings = this.settings();
        return !!settings?.idleCheckEnabled && this.playingMillis >= settings.idleCheckMinutes * 60_000;
    }

    onPlaybackStopped() {
        this.lastTick = undefined;
    }

    onAutoAdvance(): boolean {
        const settings = this.settings();
        this.autoAdvancedEpisodes++;
        return !!settings?.idleCheckEnabled && this.autoAdvancedEpisodes >= settings.idleCheckEpisodes;
    }
}
