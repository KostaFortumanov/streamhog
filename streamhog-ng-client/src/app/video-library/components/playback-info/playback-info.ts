import { Component, computed, inject, input, output } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, EMPTY, of, switchMap, timer } from 'rxjs';
import { LucideX } from '@lucide/angular';
import { PlaybackAudioInfo, PlaybackResponse, PlaybackVideoInfo, TranscodeService } from '../../../../api';

const REASON_LABELS: Record<string, string> = {
    CONTAINER_NOT_SUPPORTED: 'Container not supported',
    VIDEO_CODEC_NOT_SUPPORTED: 'Video codec not supported',
    AUDIO_CODEC_NOT_SUPPORTED: 'Audio codec not supported',
    BITRATE_TOO_HIGH: 'Bitrate too high',
    AUDIO_TRACK_NOT_DEFAULT: 'Audio track selection',
    SUBTITLE_BURN_IN: 'Subtitle burn in',
};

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

    reasons = computed(() => this.playback().reasons.map(it => REASON_LABELS[it] ?? it).join(', '));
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

    videoSource(video: PlaybackVideoInfo) {
        return [
            video.codec,
            video.profile,
            this.resolution(video.width, video.height),
            video.bitDepth ? `${video.bitDepth}-bit` : undefined,
            video.hdr ? 'HDR' : undefined,
        ].filter(Boolean).join(' ');
    }

    videoTarget(video: PlaybackVideoInfo) {
        if (video.action === 'COPY') {
            return this.transcoding() ? 'Copy' : undefined;
        }
        return [video.encoder, this.resolution(video.outputWidth, video.outputHeight)].filter(Boolean).join(' ');
    }

    videoPipeline(video: PlaybackVideoInfo) {
        if (video.action === 'COPY') {
            return undefined;
        }
        return [
            video.hardwareAcceleration === 'NONE' ? 'Software' : video.hardwareAcceleration,
            video.hardwareAcceleration !== 'NONE' ? (video.hardwareDecode ? 'HW decode' : 'SW decode') : undefined,
            video.toneMapping !== 'NONE' ? `Tone mapping (${video.toneMapping.toLowerCase()})` : undefined,
        ].filter(Boolean).join(', ');
    }

    audioSource(audio: PlaybackAudioInfo) {
        return [audio.codec, audio.profile, this.channels(audio.channels)].filter(Boolean).join(' ');
    }

    audioTarget(audio: PlaybackAudioInfo) {
        if (audio.action === 'COPY') {
            return this.transcoding() ? 'Copy' : undefined;
        }
        return [audio.encoder, this.channels(audio.outputChannels), audio.bitrate].filter(Boolean).join(' ');
    }

    bitrate(bitsPerSecond: number) {
        return bitsPerSecond >= 1_000_000
            ? `${(bitsPerSecond / 1_000_000).toFixed(1)} Mbps`
            : `${Math.round(bitsPerSecond / 1000)} kbps`;
    }

    number(value: number | null | undefined, fractionDigits: number) {
        return value == null ? '-' : value.toFixed(fractionDigits);
    }

    seconds(value: number | null | undefined) {
        return value == null ? '-' : `${value.toFixed(1)}s`;
    }

    private resolution(width?: number | null, height?: number | null) {
        return width && height ? `${width}×${height}` : undefined;
    }

    private channels(channels?: number | null) {
        return channels ? `${channels}ch` : undefined;
    }
}
