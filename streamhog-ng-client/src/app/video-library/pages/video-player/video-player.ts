import {
    afterNextRender,
    Component,
    computed,
    ElementRef,
    HostListener,
    inject,
    Injector,
    OnDestroy,
    OnInit,
    signal,
    viewChild,
} from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { concatMap, map, Subscription, tap } from 'rxjs';
import Hls, { ErrorData, LoaderConfig } from 'hls.js';
import { ToastService } from '../../../layout/toasts/toast.service';
import {
    PlaybackResponse,
    SettingsService,
    TranscodeService,
    VideoMediaItemInfoResponse,
    VideoService,
    WatchProgressRequest,
} from '../../../../api';
import { subtitleStyleProperties } from '../../../service/subtitle-style';
import { DeviceCapabilities } from '../../../service/device-capabilities';
import { Combobox } from '@angular/aria/combobox';
import { OverlayModule } from '@angular/cdk/overlay';
import { ListboxPopup } from '../../../shared/listbox/listbox-popup';
import {
    LucideArrowLeft,
    LucideAudioLines,
    LucideClosedCaption,
    LucideFastForward,
    LucideFullscreen,
    LucideInfo,
    LucidePause,
    LucidePictureInPicture,
    LucidePlay,
    LucideRewind,
    LucideSkipBack,
    LucideSkipForward,
    LucideVolume2,
    LucideVolumeOff,
} from '@lucide/angular';
import { Loading } from '../../../shared/loading/loading';
import { RangeInput } from '../../components/range-input/range-input';
import { PlaybackInfo } from '../../components/playback-info/playback-info';
import { format } from 'date-fns';
import { toSignal } from '@angular/core/rxjs-interop';
import { QuicklinkDirective } from 'ngx-quicklink';
import { Location } from '@angular/common';
import { IdleTracker } from './idle-tracker';

type PlaybackState = WatchProgressRequest['state'];

const TRANSCODE_FRAGMENT_LOAD_POLICY: LoaderConfig = {
    maxTimeToFirstByteMs: 60_000,
    maxLoadTimeMs: 120_000,
    timeoutRetry: { maxNumRetry: 2, retryDelayMs: 0, maxRetryDelayMs: 0 },
    errorRetry: { maxNumRetry: 3, retryDelayMs: 1000, maxRetryDelayMs: 8000 },
};

@Component({
    selector: 'video-player',
    templateUrl: './video-player.html',
    styleUrl: './video-player.scss',
    imports: [
        LucideArrowLeft,
        Loading,
        RangeInput,
        LucideSkipBack,
        LucideRewind,
        LucidePause,
        LucideFastForward,
        LucideSkipForward,
        LucideClosedCaption,
        LucideAudioLines,
        LucideVolume2,
        LucidePictureInPicture,
        LucideFullscreen,
        LucideInfo,
        PlaybackInfo,
        LucideVolumeOff,
        LucidePlay,
        RouterLink,
        QuicklinkDirective,
        Combobox,
        OverlayModule,
        ListboxPopup,
    ],
})
export class VideoPlayer implements OnInit, OnDestroy {
    route = inject(ActivatedRoute);
    router = inject(Router);
    location = inject(Location);
    toastService = inject(ToastService);
    videoService = inject(VideoService);
    transcodeService = inject(TranscodeService);
    deviceCapabilities = inject(DeviceCapabilities);
    injector = inject(Injector);
    settingsService = inject(SettingsService);

    videoElement = viewChild.required<ElementRef<HTMLVideoElement>>('video');

    mediaInfo = signal<VideoMediaItemInfoResponse | undefined>(undefined);
    loading = signal(false);
    playing = signal(false);
    duration = signal(0);
    currentTime = signal(0);
    muted = signal(false);
    volume = signal(100);
    showControls = signal(false);
    selectedSubtitleId = signal<number | undefined>(undefined);
    selectedAudioId = signal<number | undefined>(undefined);
    playback = signal<PlaybackResponse | undefined>(undefined);
    showPlaybackInfo = signal(false);
    subtitleUrls = signal<Record<number, string>>({});
    pendingSubtitleIds = signal<ReadonlySet<number>>(new Set());
    subtitleLoading = computed(() => {
        const id = this.selectedSubtitleId();
        return id !== undefined && this.pendingSubtitleIds().has(id);
    });

    textSubtitleStreams = computed(() =>
        this.mediaInfo()?.subtitleStreams.filter(it => it.textStream) ?? [],
    );
    selectableSubtitleStreams = computed(() =>
        this.mediaInfo()?.subtitleStreams.filter(it => it.textStream || it.imageStream) ?? [],
    );
    subtitleOptions = computed<{
        id: number | undefined;
        displayLabel: string;
    }[]>(() => [
        { id: undefined, displayLabel: 'Off' },
        ...this.selectableSubtitleStreams().map(it => ({ id: it.id, displayLabel: it.displayLabel })),
    ]);
    selectedSubtitle = computed(() =>
        this.subtitleOptions().find(it => it.id === this.selectedSubtitleId()),
    );
    audioOptions = computed(() =>
        this.mediaInfo()?.audioStreams.map(it => ({ id: it.id, displayLabel: it.displayLabel })) ?? [],
    );
    selectedAudio = computed(() =>
        this.audioOptions().find(it => it.id === this.selectedAudioId()),
    );

    formattedCurrentTime = computed(() => this.formatTime(this.currentTime()));
    endsAt = computed(() => {
        const remaining = this.duration() - this.currentTime();
        return format(new Date(Date.now() + remaining * 1000), 'p');
    });
    title = computed(() => {
        const mediaInfo = this.mediaInfo();
        if (mediaInfo !== undefined) {
            if (mediaInfo.type == 'EPISODE') {
                const pad = (n?: number | null) => n?.toString().padStart(2, '0');
                const episodes = mediaInfo.episodeEndNumber
                    ? `E${pad(mediaInfo.episodeNumber)}-E${pad(mediaInfo.episodeEndNumber)}`
                    : `E${pad(mediaInfo.episodeNumber)}`;
                return `${mediaInfo.tvShowTitle} - S${pad(mediaInfo.seasonNumber)}${episodes} - ${mediaInfo.title ?? ''}`;
            } else {
                return mediaInfo.title ?? '';
            }
        }

        return '';
    });
    readonly pipSupported = signal(document.pictureInPictureEnabled);

    clientSettings = toSignal(this.settingsService.findClientSettings());
    subtitleStyle = computed(() => {
        const settings = this.clientSettings();
        return settings ? subtitleStyleProperties(settings) : {};
    });

    private readonly reportIntervalSeconds = computed(() => this.clientSettings()?.progressReportIntervalSeconds ?? 10);
    readonly seekBackSeconds = computed(() => this.clientSettings()?.seekBackSeconds ?? 10);
    readonly seekForwardSeconds = computed(() => this.clientSettings()?.seekForwardSeconds ?? 30);

    private readonly idleTracker = new IdleTracker(this.clientSettings);
    readonly askStillWatching = signal(false);
    private stillWatchingNextId?: number;

    private lastReportedSeconds: number | null = null;
    private lastReportedState?: PlaybackState;

    private hls?: Hls;
    private playbackSubscription?: Subscription;
    private startSeconds = 0;
    private autoplay = true;
    private initialized = false;
    private mediaErrorRecovered = false;
    private networkErrorRetried = false;
    private loadingSubtitleIds = new Set<number>();
    private subtitleSubscriptions = new Subscription();

    ngOnInit() {
        this.route.params.pipe(
            tap(() => this.loading.set(true)),
            map(params => +params['id']),
            concatMap(id => this.videoService.getMediaItemInfo(id)),
        ).subscribe({
            next: info => {
                this.initialized = false;
                this.clearSubtitles();
                this.mediaInfo.set(info);
                this.selectedAudioId.set(info.audioStreamId ?? undefined);
                this.selectedSubtitleId.set(info.subtitleStreamId ?? undefined);
                this.loadSubtitle(this.selectedSubtitleId());
                this.startPlayback(this.consumeStartOver() ? 0 : info.playbackPositionMillis / 1000);
            },
            error: () => this.onLoadError(),
        });
    }

    private consumeStartOver(): boolean {
        const startOver = this.route.snapshot.queryParamMap.get('startOver') === 'true';
        if (startOver) {
            this.router.navigate([], {
                relativeTo: this.route,
                queryParams: { startOver: null },
                queryParamsHandling: 'merge',
                replaceUrl: true,
            }).then();
        }
        return startOver;
    }

    togglePlay() {
        const video = this.videoElement().nativeElement;
        if (video.paused) {
            video.play().then();
            this.playing.set(true);
        } else {
            video.pause();
            this.playing.set(false);
            this.showControls.set(true);
        }
    }

    onSeek(seconds: number) {
        this.currentTime.set(seconds);
        this.videoElement().nativeElement.currentTime = seconds;
    }

    seek(amount: number) {
        this.currentTime.set(this.videoElement().nativeElement.currentTime + amount);
        this.videoElement().nativeElement.currentTime = this.currentTime();
    }

    onVolumeChange(value: number) {
        this.volume.set(value);
        this.videoElement().nativeElement.volume = this.volume() / 100;
    }

    changeVolume(amount: number) {
        this.volume.update(it => Math.max(0, Math.min(it + amount, 100)));
        this.videoElement().nativeElement.volume = this.volume() / 100;
    }

    onTimeUpdate() {
        const video = this.videoElement().nativeElement;
        this.currentTime.set(video.currentTime);
        if (!video.paused && this.idleTracker.onPlayingTick()) {
            video.pause();
            this.showStillWatching();
        }
        if (Math.abs(this.currentTime() - (this.lastReportedSeconds ?? 0)) >= this.reportIntervalSeconds()) {
            this.updateWatchProgress();
        }
    }

    onPause() {
        this.playing.set(false);
        this.idleTracker.onPlaybackStopped();
        this.updateWatchProgress();
    }

    onEnded() {
        const nextMediaItemId = this.mediaInfo()?.nextMediaItemId;
        this.idleTracker.onPlaybackStopped();
        if (nextMediaItemId) {
            this.updateWatchProgress();
            if (!(this.clientSettings()?.autoplayEnabled ?? true)) {
                this.showControls.set(true);
                return;
            }
            if (this.idleTracker.onAutoAdvance()) {
                this.showStillWatching(nextMediaItemId);
                return;
            }
            this.router.navigate(['/video', nextMediaItemId], { replaceUrl: true }).then();
        } else {
            this.onBack();
        }
    }

    onLoadedMetadata() {
        this.loading.set(false);
        const video = this.videoElement().nativeElement;
        this.duration.set(video.duration);

        if (Math.abs(video.currentTime - this.startSeconds) > 0.5) {
            video.currentTime = this.startSeconds;
        }
        this.currentTime.set(video.currentTime);
        this.applyTextTrack();

        if (this.autoplay) {
            video.play().catch(() => this.playing.set(false));
        }

        if (this.initialized) {
            return;
        }
        this.initialized = true;
        this.updateWatchProgress();
        this.lastReportedSeconds = video.currentTime;

        if ('mediaSession' in navigator) {
            const backdropUrl = this.mediaInfo()?.backdropUrl;
            navigator.mediaSession.metadata = new MediaMetadata({
                title: this.title(),
                artwork: backdropUrl ? [{ src: backdropUrl }] : [],
            });
            navigator.mediaSession.setActionHandler('play', () => this.onMediaSessionToggle());
            navigator.mediaSession.setActionHandler('pause', () => this.onMediaSessionToggle());
        }
    }

    private onMediaSessionToggle() {
        this.onUserInteraction();
        if (this.askStillWatching()) {
            this.continueWatching();
        } else {
            this.togglePlay();
        }
    }

    private showStillWatching(nextMediaItemId?: number) {
        this.stillWatchingNextId = nextMediaItemId;
        this.askStillWatching.set(true);
        this.showControls.set(false);
    }

    continueWatching() {
        const nextMediaItemId = this.stillWatchingNextId;
        this.stillWatchingNextId = undefined;
        this.askStillWatching.set(false);
        this.idleTracker.onInteraction();
        if (nextMediaItemId) {
            this.router.navigate(['/video', nextMediaItemId], { replaceUrl: true }).then();
        } else {
            this.videoElement().nativeElement.play().catch(() => this.playing.set(false));
        }
    }

    @HostListener('window:keydown')
    @HostListener('window:pointerdown')
    @HostListener('window:wheel')
    onUserInteraction() {
        this.idleTracker.onInteraction();
    }

    onPlaying() {
        this.playing.set(true);
        this.mediaErrorRecovered = false;
        this.networkErrorRetried = false;
        if (this.initialized && this.lastReportedState !== 'PLAYING') {
            this.updateWatchProgress();
        }
    }

    onLoadError() {
        this.loading.set(false);
        this.toastService.error('Playback error');
    }

    async togglePiP() {
        const video = this.videoElement().nativeElement;
        try {
            if (document.pictureInPictureElement) {
                await document.exitPictureInPicture();
            } else {
                await video.requestPictureInPicture();
            }
        } catch {
        }
    }

    formatTime(seconds: number) {
        const hour = Math.floor(seconds / 3600);
        const minute = Math.floor((seconds % 3600) / 60);
        const second = Math.floor(seconds % 60);

        const minutesAndSeconds =
            `${minute.toString().padStart(2, '0')}:${second.toString().padStart(2, '0')}`;

        if (hour > 0) {
            return `${hour.toString().padStart(2, '0')}:${minutesAndSeconds}`;
        } else {
            return minutesAndSeconds;
        }
    }

    onBack() {
        this.location.back();
    }

    onSubtitleChange(option: { id: number | undefined, displayLabel: string }) {
        const burnedIn = this.playback()?.burnInSubtitleStreamId != null;
        const burnIn = this.selectableSubtitleStreams().some(it => it.id === option.id && it.imageStream);
        this.selectedSubtitleId.set(option.id);
        if (burnedIn || burnIn) {
            this.reloadPlayback();
        } else {
            this.applyTextTrack();
        }
        this.updateWatchProgress(true);
    }

    onAudioChange(option: { id: number, displayLabel: string }) {
        if (option.id === this.selectedAudioId()) {
            return;
        }
        this.selectedAudioId.set(option.id);
        this.reloadPlayback();
        this.updateWatchProgress(true);
    }

    private startPlayback(startSeconds: number, autoplay = true) {
        const mediaInfo = this.mediaInfo();
        if (!mediaInfo) {
            return;
        }

        this.loading.set(true);
        this.startSeconds = startSeconds;
        this.autoplay = autoplay;
        this.playbackSubscription?.unsubscribe();
        this.playbackSubscription = this.videoService.createPlayback(mediaInfo.id, {
            capabilities: this.deviceCapabilities.get(),
            audioStreamId: this.selectedAudioId(),
            subtitleStreamId: this.selectedSubtitleId(),
            startPositionMillis: Math.floor(startSeconds * 1000),
        }).subscribe({
            next: playback => this.attachPlayback(playback),
            error: () => this.onLoadError(),
        });
    }

    private reloadPlayback() {
        const video = this.videoElement().nativeElement;
        this.startPlayback(video.currentTime, !video.paused);
    }

    private attachPlayback(playback: PlaybackResponse) {
        this.detachPlayback();
        this.playback.set(playback);
        this.selectedAudioId.set(playback.audioStreamId ?? undefined);

        const video = this.videoElement().nativeElement;
        if (playback.method === 'TRANSCODE' && Hls.isSupported()) {
            this.hls = new Hls({
                startPosition: this.startSeconds,
                // segments are produced on demand, a seek can take a while to restart the transcode
                fragLoadPolicy: { default: TRANSCODE_FRAGMENT_LOAD_POLICY },
            });
            this.hls.on(Hls.Events.ERROR, (_, data) => this.onHlsError(data));
            this.hls.loadSource(playback.url);
            this.hls.attachMedia(video);
        } else {
            video.src = playback.url;
        }
    }

    private detachPlayback() {
        this.hls?.destroy();
        this.hls = undefined;

        const sessionId = this.playback()?.sessionId;
        if (sessionId) {
            this.transcodeService.deleteTranscodeSession(sessionId).subscribe();
        }
        this.playback.set(undefined);
    }

    private onHlsError(data: ErrorData) {
        if (!data.fatal) {
            return;
        }

        if (data.type === Hls.ErrorTypes.MEDIA_ERROR && !this.mediaErrorRecovered) {
            this.mediaErrorRecovered = true;
            this.hls?.recoverMediaError();
        } else if (data.type === Hls.ErrorTypes.NETWORK_ERROR && !this.networkErrorRetried) {
            this.networkErrorRetried = true;
            this.reloadPlayback();
        } else {
            this.onLoadError();
        }
    }

    private applyTextTrack() {
        const selectedId = this.selectedSubtitleId();
        this.loadSubtitle(selectedId);

        const tracks = this.videoElement().nativeElement.textTracks;
        for (let i = 0; i < tracks.length; i++) {
            tracks[i].mode = tracks[i].id === `subtitle-${selectedId}` ? 'showing' : 'disabled';
        }
    }

    private loadSubtitle(id: number | undefined) {
        if (id === undefined || this.loadingSubtitleIds.has(id) || !this.textSubtitleStreams().some(it => it.id === id)) {
            return;
        }

        this.loadingSubtitleIds.add(id);
        this.setSubtitlePending(id, true);
        this.subtitleSubscriptions.add(this.videoService.getSubtitlesText(id).subscribe({
            next: text => {
                this.setSubtitlePending(id, false);
                const url = URL.createObjectURL(new Blob([text], { type: 'text/vtt' }));
                this.subtitleUrls.update(it => ({ ...it, [id]: url }));
                afterNextRender(() => this.applyTextTrack(), { injector: this.injector });
            },
            error: () => {
                this.setSubtitlePending(id, false);
                this.loadingSubtitleIds.delete(id);
                this.toastService.error('Failed to load subtitles');
            },
        }));
    }

    private setSubtitlePending(id: number, pending: boolean) {
        this.pendingSubtitleIds.update(ids => {
            const next = new Set(ids);
            if (pending) {
                next.add(id);
            } else {
                next.delete(id);
            }
            return next;
        });
    }

    private clearSubtitles() {
        this.subtitleSubscriptions.unsubscribe();
        this.subtitleSubscriptions = new Subscription();
        this.loadingSubtitleIds.clear();
        this.pendingSubtitleIds.set(new Set());
        Object.values(this.subtitleUrls()).forEach(url => URL.revokeObjectURL(url));
        this.subtitleUrls.set({});
    }

    private clickTimeout: any = null;
    private lastTapTime = 0;

    onVideoPointerDown(event: PointerEvent) {
        if (event.button !== 0) {
            return;
        }

        if (this.clickTimeout) {
            clearTimeout(this.clickTimeout);
            this.clickTimeout = null;
        }

        const now = Date.now();
        const isDoubleTap = now - this.lastTapTime < 250;
        this.lastTapTime = now;

        if (isDoubleTap) {
            this.toggleFullscreen();
        } else {
            if (event.pointerType === 'touch' && !this.showControls()) {
                this.onShowControls();
            } else {
                this.clickTimeout = setTimeout(() => {
                    this.togglePlay();
                    this.clickTimeout = null;
                }, 250);
            }
        }
    }

    @HostListener('window:keydown.space', ['$event'])
    @HostListener('window:keydown.k', ['$event'])
    keyboardPlay(event: Event): void {
        event.preventDefault();
        if (this.askStillWatching()) {
            this.continueWatching();
            return;
        }
        this.onShowControls();
        this.togglePlay();
    }

    @HostListener('window:keydown.arrowleft', ['$event'])
    @HostListener('window:keydown.j', ['$event'])
    keyboardSeekBack(event: Event): void {
        event.preventDefault();
        this.onShowControls();
        this.seek(-this.seekBackSeconds());
    }

    @HostListener('window:keydown.arrowright', ['$event'])
    @HostListener('window:keydown.l', ['$event'])
    keyboardSeekForward(event: Event): void {
        event.preventDefault();
        this.onShowControls();
        this.seek(this.seekForwardSeconds());
    }

    @HostListener('window:keydown.f')
    toggleFullscreen() {
        const container = this.videoElement().nativeElement.closest('.player') as HTMLElement;

        if (!document.fullscreenElement) {
            container.requestFullscreen().then(() => {
                if ('screen' in window && 'orientation' in screen && screen.orientation.type != 'landscape-primary') {
                    try {
                        (screen.orientation as any)?.lock('landscape');
                    } catch (e) {
                    }
                }
            });
        } else {
            document.exitFullscreen().then(() => {
                if ('screen' in window && 'orientation' in screen) {
                    try {
                        (screen.orientation as any).unlock();
                    } catch (e) {
                    }
                }
            });
        }
    }

    @HostListener('window:keydown.i')
    togglePlaybackInfo() {
        this.showPlaybackInfo.update(it => !it);
    }

    @HostListener('window:keydown.m')
    toggleMute() {
        this.muted.update(it => !it);
    }

    @HostListener('window:keydown.arrowup', ['$event'])
    keyboardVolumeUp(event: Event): void {
        event.preventDefault();
        this.changeVolume(5);
    }

    @HostListener('window:keydown.arrowdown', ['$event'])
    keyboardVolumeDown(event: Event): void {
        event.preventDefault();
        this.changeVolume(-5);
    }

    @HostListener('wheel', ['$event'])
    volumeMouseWheel(event: WheelEvent) {
        event.preventDefault();
        if (event.deltaY > 0) {
            this.changeVolume(-5);
        } else if (event.deltaY < 0) {
            this.changeVolume(5);
        }
    }

    private hideTimeout?: any;

    @HostListener('window:mousemove')
    @HostListener('window:touchmove')
    onShowControls() {
        this.showControls.set(true);
        clearTimeout(this.hideTimeout);

        this.hideTimeout = setTimeout(() => {
            this.showControls.set(false);
        }, 2000);
    }

    /**
     * Closing the tab doesn't destroy the component, and requests of the services are cancelled when the page goes away.
     * A beacon isn't, and works in more browsers than fetch with keepalive, but it can only send POST requests.
     * That's why fetch is used for the DELETE.
     */
    @HostListener('window:pagehide')
    onPageHide() {
        const sessionId = this.playback()?.sessionId;
        if (sessionId) {
            fetch(`/api/transcode/${sessionId}`, { method: 'DELETE', keepalive: true }).catch(() => undefined);
        }

        const mediaItemId = this.mediaInfo()?.id;
        if (mediaItemId === undefined || !this.initialized) {
            return;
        }
        this.lastReportedState = 'STOPPED';
        navigator.sendBeacon(
            `/api/video/${mediaItemId}/watch_progress`,
            new Blob([JSON.stringify(this.watchProgress('STOPPED'))], { type: 'application/json' }),
        );
    }

    ngOnDestroy() {
        if (this.initialized) {
            this.updateWatchProgress(true, 'STOPPED');
        }
        clearTimeout(this.hideTimeout);
        clearTimeout(this.clickTimeout);

        this.playbackSubscription?.unsubscribe();
        this.detachPlayback();
        this.clearSubtitles();

        const video = this.videoElement().nativeElement;
        video.pause();
        video.removeAttribute('src');
        video.load();

        navigator.mediaSession.metadata = null;
        navigator.mediaSession.playbackState = 'none';
        navigator.mediaSession.setActionHandler('play', null);
        navigator.mediaSession.setActionHandler('pause', null);

        if (document.pictureInPictureElement) {
            document.exitPictureInPicture().then();
        }
    }

    private updateWatchProgress(force = false, state = this.playbackState()) {
        const mediaItemId = this.mediaInfo()?.id;
        const positionSeconds = this.currentTime();
        const changed = positionSeconds !== this.lastReportedSeconds || state !== this.lastReportedState;
        if (mediaItemId === undefined || (!force && !changed)) {
            return;
        }

        this.lastReportedSeconds = positionSeconds;
        this.lastReportedState = state;
        this.videoService.updateWatchProgress(mediaItemId, this.watchProgress(state)).subscribe();
    }

    private watchProgress(state: PlaybackState): WatchProgressRequest {
        return {
            playbackPositionMillis: Math.floor(this.currentTime() * 1000),
            audioId: this.selectedAudioId(),
            subtitleId: this.selectedSubtitleId(),
            state,
        };
    }

    private playbackState(): PlaybackState {
        return this.videoElement().nativeElement.paused ? 'PAUSED' : 'PLAYING';
    }
}
