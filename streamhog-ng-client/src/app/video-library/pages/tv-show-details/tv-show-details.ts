import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { LucidePlay, LucideRotateCcw } from '@lucide/angular';
import { NgOptimizedImage } from '@angular/common';
import { MediaService, TvShowStatus } from '../../../../api';
import { Backdrop } from '../../../shared/backdrop/backdrop';
import { HorizontalScroller } from '../../../shared/horizontal-scroller/horizontal-scroller';
import { CastCard } from '../../../shared/cast-card/cast-card';
import { castKey } from '../../../shared/cast-card/cast-key';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { ItemCard } from '../../../shared/thumbnail/item-card';
import { Ratings } from '../../../shared/ratings/ratings';
import { QuicklinkDirective } from 'ngx-quicklink';
import { ItemActions } from '../../../shared/item-actions/item-actions';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { staleWhileReloading } from '../../../shared/item-actions/stale-while-reloading';
import { LoadError } from '../../../shared/load-error/load-error';

@Component({
    selector: 'streamhog-tv-show-details',
    imports: [
        RouterLink,
        QuicklinkDirective,
        LucidePlay,
        LucideRotateCcw,
        ItemActions,
        NgOptimizedImage,
        Backdrop,
        HorizontalScroller,
        CastCard,
        EpisodeRow,
        ItemCard,
        Ratings,
        LoadError,
    ],
    templateUrl: './tv-show-details.html',
    styleUrl: './tv-show-details.scss',
})
export class TvShowDetails {
    protected readonly castKey = castKey;

    route = inject(ActivatedRoute);
    mediaService = inject(MediaService);

    tvShowId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    private load = staleWhileReloading();
    info = rxResource({
        params: () => ({ id: this.tvShowId() }),
        stream: ({ params }) => {
            if (params.id) {
                return this.load(params, this.mediaService.getTvShowDetails(params.id));
            }

            return of(null);
        },
    });

    readonly statusLabels: Record<TvShowStatus, string> = {
        CONTINUING: 'Continuing',
        ENDED: 'Ended',
        CANCELED: 'Canceled',
        UPCOMING: 'Upcoming',
    };

    constructor() {
        reloadOnItemActions(this.info);
    }
}
