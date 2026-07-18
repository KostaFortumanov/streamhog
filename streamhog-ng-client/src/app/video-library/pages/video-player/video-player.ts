import {
    Component,
    computed,
    ElementRef,
    HostListener,
    inject,
    OnDestroy,
    OnInit,
    signal,
    viewChild,
} from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { concatMap, map, tap } from 'rxjs';
import { ToastService } from '../../../layout/toasts/toast.service';
import { VideoMediaItemInfoResponse, VideoService } from '../../../../api';
import { Combobox } from '@angular/aria/combobox';
import { OverlayModule } from '@angular/cdk/overlay';
import { ListboxPopup } from '../../../shared/listbox/listbox-popup';
import {
    LucideArrowLeft,
    LucideClosedCaption,
    LucideFastForward,
    LucideFullscreen,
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
import { format } from 'date-fns';
import { QuicklinkDirective } from 'ngx-quicklink';
import { Location } from '@angular/common';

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
        LucideVolume2,
        LucidePictureInPicture,
        LucideFullscreen,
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

    textSubtitleStreams = computed(() =>
        this.mediaInfo()?.subtitleStreams.filter(it => it.textStream) ?? [],
    );
    subtitleOptions = computed<{
        id: number | undefined;
        displayLabel: string;
    }[]>(() => [
        { id: undefined, displayLabel: 'Off' },
        ...this.textSubtitleStreams().map(it => ({ id: it.id, displayLabel: it.displayLabel })),
    ]);
    selectedSubtitle = computed(() =>
        this.subtitleOptions().find(it => it.id === this.selectedSubtitleId()),
    );

    formattedCurrentTime = computed(() => this.formatTime(this.currentTime()));
    endsAt = computed(() => {
        const remaining = this.duration() - this.currentTime();
        return format(new Date(Date.now() + remaining * 1000), 'p');
    });
    videoSrc = computed(() => {
        const mediaItemId = this.mediaInfo()?.id;
        return mediaItemId ? `/api/video/${mediaItemId}/stream` : undefined;
    });
    title = computed(() => {
        const mediaInfo = this.mediaInfo();
        if (mediaInfo !== undefined) {
            if (mediaInfo.type == 'EPISODE') {
                return `${mediaInfo.tvShowTitle} - S${mediaInfo.seasonNumber?.toString().padStart(2, '0')}E${mediaInfo.episodeNumber?.toString().padStart(2, '0')} - ${mediaInfo.title}`;
            } else {
                return mediaInfo.title;
            }
        }

        return '';
    });
    pipSupported = computed(() => !!this.videoElement().nativeElement.requestPictureInPicture);

    // TODO config
    private readonly reportIntervalSeconds = 10;
    private lastReportedSeconds: number | null = null;

    ngOnInit() {
        this.route.params.pipe(
            tap(() => this.loading.set(true)),
            map(params => +params['id']),
            concatMap(id => this.videoService.getMediaItemInfo(id)),
        ).subscribe({
            next: info => this.mediaInfo.set(info),
            error: () => this.onLoadError(),
        });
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
        this.currentTime.set(this.videoElement().nativeElement.currentTime);
        if (Math.abs(this.currentTime() - (this.lastReportedSeconds ?? 0)) >= this.reportIntervalSeconds) {
            this.updateWatchProgress();
        }
    }

    onPause() {
        this.playing.set(false);
        this.updateWatchProgress();
    }

    onEnded() {
        const nextMediaItemId = this.mediaInfo()?.nextMediaItemId;
        if (nextMediaItemId) {
            this.updateWatchProgress();
            this.router.navigate(['/video', nextMediaItemId], { replaceUrl: true }).then();
        } else {
            this.onBack();
        }
    }

    onLoadedMetadata() {
        this.loading.set(false);
        const video = this.videoElement().nativeElement;
        this.duration.set(video.duration);

        const mediaInfo = this.mediaInfo();
        if (mediaInfo && mediaInfo.playbackPositionMillis > 0) {
            video.currentTime = mediaInfo.playbackPositionMillis / 1000;
        } else {
            video.currentTime = 0;
        }
        this.currentTime.set(video.currentTime);
        this.updateWatchProgress();
        this.lastReportedSeconds = video.currentTime;

        const subtitleId = mediaInfo?.subtitleStreamId ?? this.textSubtitleStreams().find(it => it.default)?.id;
        this.selectedSubtitleId.set(subtitleId);
        this.applyTextTrack();

        video.play().then();

        if ('mediaSession' in navigator) {
            const backdropUrl = this.mediaInfo()?.backdropUrl;
            navigator.mediaSession.metadata = new MediaMetadata({
                title: this.title(),
                artwork: backdropUrl ? [{ src: backdropUrl }] : [],
            });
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
        this.selectedSubtitleId.set(option.id);
        this.applyTextTrack();
        this.updateWatchProgress(true);
    }

    private applyTextTrack() {
        const tracks = this.videoElement().nativeElement.textTracks;
        const streams = this.textSubtitleStreams();
        const selectedId = this.selectedSubtitleId();
        for (let i = 0; i < streams.length; i++) {
            tracks[i].mode = streams[i].id === selectedId ? 'showing' : 'disabled';
        }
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
        this.onShowControls();
        this.togglePlay();
    }

    @HostListener('window:keydown.arrowleft', ['$event'])
    @HostListener('window:keydown.j', ['$event'])
    keyboardSeekBack(event: Event): void {
        event.preventDefault();
        this.onShowControls();
        this.seek(-10);
    }

    @HostListener('window:keydown.arrowright', ['$event'])
    @HostListener('window:keydown.l', ['$event'])
    keyboardSeekForward(event: Event): void {
        event.preventDefault();
        this.onShowControls();
        this.seek(30);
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

    @HostListener('window:keydown.m')
    toggleMute() {
        this.videoElement().nativeElement.volume = this.muted() ? this.volume() / 100 : 0;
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

    ngOnDestroy() {
        this.updateWatchProgress();
        clearTimeout(this.hideTimeout);
        clearTimeout(this.clickTimeout);

        const video = this.videoElement().nativeElement;
        video.pause();
        video.removeAttribute('src');
        video.load();

        navigator.mediaSession.metadata = null;
        navigator.mediaSession.playbackState = 'none';

        if (document.pictureInPictureElement) {
            document.exitPictureInPicture().then();
        }
    }

    private updateWatchProgress(force = false) {
        const mediaItemId = this.mediaInfo()?.id;
        const positionSeconds = this.currentTime();
        if (mediaItemId === undefined || (!force && positionSeconds === this.lastReportedSeconds)) {
            return;
        }

        this.lastReportedSeconds = positionSeconds;
        this.videoService.updateWatchProgress(mediaItemId, {
            playbackPositionMillis: Math.floor(positionSeconds * 1000),
            subtitleId: this.selectedSubtitleId(),
        }).subscribe();
    }
}
