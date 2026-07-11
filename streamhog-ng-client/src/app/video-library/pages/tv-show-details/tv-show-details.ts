import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of, startWith } from 'rxjs';
import { LucideCheck, LucideEllipsisVertical, LucidePlay } from '@lucide/angular';
import { NgOptimizedImage } from '@angular/common';
import { MediaService } from '../../../../api';
import { Backdrop } from '../../../shared/backdrop/backdrop';
import { HorizontalScroller } from '../../../shared/horizontal-scroller/horizontal-scroller';
import { CastCard } from '../../../shared/cast-card/cast-card';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { ItemCard } from '../../../shared/thumbnail/item-card';
import { Ratings } from '../../../shared/ratings/ratings';
import { QuicklinkDirective } from 'ngx-quicklink';

@Component({
    selector: 'streamhog-tv-show-details',
    imports: [
        RouterLink,
        QuicklinkDirective,
        LucidePlay,
        LucideCheck,
        LucideEllipsisVertical,
        NgOptimizedImage,
        Backdrop,
        HorizontalScroller,
        CastCard,
        EpisodeRow,
        ItemCard,
        Ratings,
    ],
    templateUrl: './tv-show-details.html',
    styleUrl: './tv-show-details.scss',
})
export class TvShowDetails {
    route = inject(ActivatedRoute);
    mediaService = inject(MediaService);

    tvShowId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    info = rxResource({
        params: () => ({ id: this.tvShowId() }),
        stream: ({ params }) => {
            if (params.id) {
                return this.mediaService.getTvShowDetails(params.id).pipe(startWith(undefined));
            }

            return of(null);
        },
    });
}
