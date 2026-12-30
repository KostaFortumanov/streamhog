import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { LucideChevronRight } from '@lucide/angular';
import { MediaService, SeasonResponse } from '../../../../api';
import { Select } from '../../../shared/select/select';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { QuicklinkDirective } from 'ngx-quicklink';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { staleWhileReloading } from '../../../shared/item-actions/stale-while-reloading';
import { LoadError } from '../../../shared/load-error/load-error';

@Component({
    selector: 'streamhog-season-details',
    imports: [
        Select,
        RouterLink,
        QuicklinkDirective,
        LucideChevronRight,
        EpisodeRow,
        LoadError,
    ],
    templateUrl: './season-details.html',
    styleUrl: './season-details.scss',
})
export class SeasonDetails {
    route = inject(ActivatedRoute);
    router = inject(Router);
    mediaService = inject(MediaService);

    tvShowId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    seasonNumber = toSignal(this.route.params.pipe(map(params => +params['seasonNumber'])));

    private loadSeasons = staleWhileReloading();
    seasons = rxResource({
        params: () => ({ tvShowId: this.tvShowId() }),
        stream: ({ params }) => params.tvShowId
            ? this.loadSeasons(params, this.mediaService.getTvShowSeasons(params.tvShowId))
            : of([] as SeasonResponse[]),
    });

    selectedSeason = computed(() =>
        (this.seasons.value() ?? []).find(season => season.number === this.seasonNumber()));

    private loadSeasonDetails = staleWhileReloading();
    seasonDetails = rxResource({
        params: () => ({ tvShowId: this.tvShowId(), seasonNumber: this.seasonNumber() }),
        stream: ({ params }) => params.tvShowId && params.seasonNumber != undefined && !isNaN(params.seasonNumber)
            ? this.loadSeasonDetails(params, this.mediaService.getSeasonDetails(params.tvShowId, params.seasonNumber))
            : of(null),
    });

    constructor() {
        reloadOnItemActions(this.seasons, this.seasonDetails);
    }

    onSeasonChange(season: SeasonResponse) {
        this.router.navigate(['/tv_show', this.tvShowId(), 'season', season.number]).then();
    }
}
