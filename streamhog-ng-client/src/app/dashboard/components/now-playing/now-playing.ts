import { Component, computed, input, output } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map, timer } from 'rxjs';
import { AccordionContent, AccordionGroup, AccordionPanel, AccordionTrigger } from '@angular/aria/accordion';
import { LucideChevronDown, LucidePause, LucidePlay, LucideTrash } from '@lucide/angular';
import { format } from 'date-fns';
import {
    ActivePlaybackResponse,
    ActiveTranscodeResponse,
    NetworkUsageResponse,
    PlaybackResponse,
} from '../../../../api';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import {
    audioSource,
    audioTarget,
    bitrateLabel,
    transcodeReasons,
    videoPipeline,
    videoSource,
    videoTarget,
} from '../../../shared/playback/playback-labels';
import { Activity } from '../../models/activity';
import { UsagePoint } from '../../models/usage-point';
import { NetworkChart } from '../network-chart/network-chart';

@Component({
    selector: 'streamhog-now-playing',
    imports: [
        AccordionContent,
        AccordionGroup,
        AccordionPanel,
        AccordionTrigger,
        NgOptimizedImage,
        RouterLink,
        LucideChevronDown,
        LucidePause,
        LucidePlay,
        LucideTrash,
        DateFormatPipe,
        NetworkChart,
    ],
    templateUrl: './now-playing.html',
    styleUrl: './now-playing.scss',
})
export class NowPlaying {
    activity = input.required<Activity>();
    network = input<NetworkUsageResponse>();
    averagedNetwork = input.required<boolean>();
    currentSessionId = input<number>();
    remove = output<ActivePlaybackResponse>();

    protected readonly reasons = transcodeReasons;
    protected readonly bitrate = bitrateLabel;
    protected readonly videoSource = videoSource;
    protected readonly videoTarget = videoTarget;
    protected readonly videoPipeline = videoPipeline;
    protected readonly audioSource = audioSource;
    protected readonly audioTarget = audioTarget;

    private now = toSignal(timer(0, 1000).pipe(map(() => Date.now())));

    playbacks = computed(() => {
        const { playbacks, receivedAt } = this.activity();
        const sinceReceived = Math.max((this.now() ?? receivedAt) - receivedAt, 0);
        return playbacks.map(playback => {
            const elapsed = playback.state === 'PLAYING' ? sinceReceived : 0;
            const duration = playback.media.durationMillis;
            const position = Math.min(playback.positionMillis + elapsed, duration);
            return {
                ...playback,
                position: this.time(position),
                duration: this.time(duration),
                endsAt: playback.state === 'PLAYING' ? format(Date.now() + duration - position, 'p') : undefined,
                transcoder: playback.transcode ? this.transcoder(playback.transcode, position) : undefined,
                percent: duration > 0 ? position / duration * 100 : 0,
            };
        });
    });

    private networkPoints = computed(() => {
        const samples = this.network()?.samples ?? [];
        return new Map(this.activity().playbacks.map(({ id }) => [id, samples.map<UsagePoint>(sample => ({
            timeMillis: sample.timeMillis,
            value: sample.streams.find(it => it.playbackId === id)?.bitsPerSecond ?? 0,
        }))]));
    });

    points(playback: ActivePlaybackResponse) {
        return this.networkPoints().get(playback.id) ?? [];
    }

    method(playback: PlaybackResponse) {
        if (playback.method === 'DIRECT') {
            return 'Direct play';
        }
        return playback.videoAction === 'TRANSCODE' ? 'Transcoding video' :
            playback.audioAction === 'TRANSCODE' ? 'Transcoding audio' : 'Remuxing';
    }

    stateLabel(playback: ActivePlaybackResponse) {
        return playback.state === 'PLAYING' ? 'Playing' : 'Paused';
    }

    private transcoder(transcode: ActiveTranscodeResponse, position: number) {
        if (transcode.finished) {
            return 'Finished';
        }
        if (!transcode.running) {
            return 'Stopped';
        }
        return [
            transcode.speed ? `${transcode.speed.toFixed(1)}x` : 'Starting',
            transcode.fps ? `${transcode.fps.toFixed(0)} fps` : undefined,
            transcode.positionMillis > position ? `${this.time(transcode.positionMillis - position)} ahead` : undefined,
        ].filter(Boolean).join(' · ');
    }

    private time(millis: number) {
        const seconds = Math.floor(millis / 1000);
        const pad = (value: number) => value.toString().padStart(2, '0');
        const hours = Math.floor(seconds / 3600);
        const minutes = Math.floor(seconds % 3600 / 60);
        return hours > 0
            ? `${hours}:${pad(minutes)}:${pad(seconds % 60)}`
            : `${minutes}:${pad(seconds % 60)}`;
    }
}
