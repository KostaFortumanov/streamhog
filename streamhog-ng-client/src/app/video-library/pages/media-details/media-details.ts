import { Component, ElementRef, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of, startWith } from 'rxjs';
import { LucideCheck, LucideChevronRight, LucideEllipsisVertical, LucidePlay } from '@lucide/angular';
import { MediaService } from '../../../../api';
import { Backdrop } from '../../../shared/backdrop/backdrop';
import { HorizontalScroller } from '../../../shared/horizontal-scroller/horizontal-scroller';
import { CastCard } from '../../../shared/cast-card/cast-card';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { NgOptimizedImage } from '@angular/common';
import { Ratings } from '../../../shared/ratings/ratings';
import { QuicklinkDirective } from 'ngx-quicklink';

@Component({
    selector: 'streamhog-media-details',
    imports: [
        RouterLink,
        QuicklinkDirective,
        LucidePlay,
        LucideCheck,
        LucideEllipsisVertical,
        Backdrop,
        HorizontalScroller,
        CastCard,
        EpisodeRow,
        LucideChevronRight,
        NgOptimizedImage,
        Ratings,
    ],
    templateUrl: './media-details.html',
    styleUrl: './media-details.scss',
})
export class MediaDetails {
    route = inject(ActivatedRoute);
    mediaService = inject(MediaService);
    host = inject(ElementRef<HTMLElement>);

    mediaId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    mediaInfo = rxResource({
        params: () => ({ mediaId: this.mediaId() }),
        stream: ({ params }) => {
            if (params.mediaId) {
                this.scrollToTop();
                return this.mediaService.getMediaDetails(params.mediaId).pipe(startWith(undefined));
            }

            return of(null);
        },
    });

    private scrollToTop() {
        const scroller = this.host.nativeElement.closest('main');
        (scroller ?? window).scrollTo({ top: 0 });
    }
}
