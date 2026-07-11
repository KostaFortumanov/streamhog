import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of, startWith } from 'rxjs';
import { LucideChevronRight } from '@lucide/angular';
import { MediaService, SeasonResponse } from '../../../../api';
import { Select } from '../../../shared/select/select';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { QuicklinkDirective } from 'ngx-quicklink';

@Component({
    selector: 'streamhog-season-details',
    imports: [
        Select,
        RouterLink,
        QuicklinkDirective,
        LucideChevronRight,
        EpisodeRow,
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

    seasons = rxResource({
        params: () => ({ tvShowId: this.tvShowId() }),
        stream: ({ params }) => params.tvShowId
            ? this.mediaService.getTvShowSeasons(params.tvShowId).pipe(startWith(undefined))
            : of([] as SeasonResponse[]),
    });

    selectedSeason = computed(() =>
        (this.seasons.value() ?? []).find(season => season.number === this.seasonNumber()));

    seasonDetails = rxResource({
        params: () => ({ tvShowId: this.tvShowId(), seasonNumber: this.seasonNumber() }),
        stream: ({ params }) => params.tvShowId && params.seasonNumber != undefined
            ? this.mediaService.getSeasonDetails(params.tvShowId, params.seasonNumber).pipe(startWith(undefined))
            : of(null),
    });

    onSeasonChange(season: SeasonResponse) {
        this.router.navigate(['/tv_show', this.tvShowId(), 'season', season.number]).then();
    }
}
