import { Component, ElementRef, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { LucideChevronRight, LucidePlay, LucideRotateCcw } from '@lucide/angular';
import { MediaService } from '../../../../api';
import { Backdrop } from '../../../shared/backdrop/backdrop';
import { HorizontalScroller } from '../../../shared/horizontal-scroller/horizontal-scroller';
import { CastCard } from '../../../shared/cast-card/cast-card';
import { castKey } from '../../../shared/cast-card/cast-key';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { NgOptimizedImage } from '@angular/common';
import { Ratings } from '../../../shared/ratings/ratings';
import { QuicklinkDirective } from 'ngx-quicklink';
import { ItemActions } from '../../../shared/item-actions/item-actions';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { staleWhileReloading } from '../../../shared/item-actions/stale-while-reloading';
import { LoadError } from '../../../shared/load-error/load-error';

@Component({
    selector: 'streamhog-media-details',
    imports: [
        RouterLink,
        QuicklinkDirective,
        LucidePlay,
        LucideRotateCcw,
        ItemActions,
        Backdrop,
        HorizontalScroller,
        CastCard,
        EpisodeRow,
        LucideChevronRight,
        NgOptimizedImage,
        Ratings,
        LoadError,
    ],
    templateUrl: './media-details.html',
    styleUrl: './media-details.scss',
})
export class MediaDetails {
    protected readonly castKey = castKey;

    route = inject(ActivatedRoute);
    mediaService = inject(MediaService);
    host = inject(ElementRef<HTMLElement>);

    mediaId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    private load = staleWhileReloading();
    mediaInfo = rxResource({
        params: () => ({ mediaId: this.mediaId() }),
        stream: ({ params }) => {
            if (params.mediaId) {
                return this.load(params, this.mediaService.getMediaDetails(params.mediaId), () => this.scrollToTop());
            }

            return of(null);
        },
    });

    constructor() {
        reloadOnItemActions(this.mediaInfo);
    }

    private scrollToTop() {
        const scroller = this.host.nativeElement.closest('main');
        (scroller ?? window).scrollTo({ top: 0 });
    }
}
