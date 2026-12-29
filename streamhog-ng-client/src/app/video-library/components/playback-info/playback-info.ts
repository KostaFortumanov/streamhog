import { Component, computed, inject, input, output } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, of, switchMap, timer } from 'rxjs';
import { LucideX } from '@lucide/angular';
import { PlaybackResponse, TranscodeService } from '../../../../api';
import {
    audioSource,
    audioTarget,
    bitrateLabel,
    transcodeReasons,
    videoPipeline,
    videoSource,
    videoTarget,
} from '../../../shared/playback/playback-labels';

@Component({
    selector: 'streamhog-playback-info',
    imports: [LucideX],
    templateUrl: './playback-info.html',
    styleUrl: './playback-info.scss',
})
export class PlaybackInfo {
    transcodeService = inject(TranscodeService);

    playback = input.required<PlaybackResponse>();
    currentTime = input(0);
    close = output();

    transcoding = computed(() => this.playback().method === 'TRANSCODE');
    sessionId = computed(() => this.playback().sessionId);
    status = toSignal(
        toObservable(this.sessionId).pipe(
            switchMap(sessionId => sessionId
                ? timer(0, 1000).pipe(
                    switchMap(() => this.transcodeService.getTranscodeStatus(sessionId).pipe(catchError(() => EMPTY))),
                )
                : of(undefined),
            ),
        ),
    );

    protected readonly reasons = transcodeReasons;
    protected readonly bitrate = bitrateLabel;
    protected readonly videoSource = videoSource;
    protected readonly videoTarget = videoTarget;
    protected readonly videoPipeline = videoPipeline;
    protected readonly audioSource = audioSource;
    protected readonly audioTarget = audioTarget;

    finished = computed(() => {
        const status = this.status();
        return !!status && !status.running && status.exitCode === 0;
    });
    transcodedAhead = computed(() => {
        const positionMillis = this.status()?.positionMillis;
        return positionMillis == null ? undefined : positionMillis / 1000 - this.currentTime();
    });
    state = computed(() => {
        const status = this.status();
        if (!status) {
            return '';
        } else if (status.running) {
            return 'Running';
        } else if (this.finished()) {
            return 'Finished';
        } else {
            return `Failed (${status.exitCode ?? 'stopped'})`;
        }
    });

    number(value: number | null | undefined, fractionDigits: number) {
        return value == null ? '-' : value.toFixed(fractionDigits);
    }

    seconds(value: number | null | undefined) {
        return value == null ? '-' : `${value.toFixed(1)}s`;
    }
}
