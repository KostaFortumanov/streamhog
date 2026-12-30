import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { LucideChevronRight } from '@lucide/angular';
import { PeopleService } from '../../../../api';
import { EpisodeRow } from '../../../shared/episode-row/episode-row';
import { QuicklinkDirective } from 'ngx-quicklink';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { LoadError } from '../../../shared/load-error/load-error';

@Component({
    selector: 'streamhog-person-tv-show-episodes',
    imports: [
        RouterLink,
        QuicklinkDirective,
        LucideChevronRight,
        EpisodeRow,
        LoadError,
    ],
    templateUrl: './person-tv-show-episodes.html',
    styleUrl: './person-tv-show-episodes.scss',
})
export class PersonTvShowEpisodes {
    route = inject(ActivatedRoute);
    peopleService = inject(PeopleService);

    personId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    tvShowId = toSignal(this.route.params.pipe(map(params => +params['tvShowId'])));

    details = rxResource({
        params: () => ({ personId: this.personId(), tvShowId: this.tvShowId() }),
        stream: ({ params }) => params.personId && params.tvShowId
            ? this.peopleService.getPersonTvShowEpisodes(params.personId, params.tvShowId)
            : of(null),
    });

    constructor() {
        reloadOnItemActions(this.details);
    }
}
