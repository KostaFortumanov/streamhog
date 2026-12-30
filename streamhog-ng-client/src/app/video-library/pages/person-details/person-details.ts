import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { NgOptimizedImage } from '@angular/common';
import {
    LucideCake,
    LucideChevronRight,
    LucideClapperboard,
    LucideMapPin,
    LucideSkull,
    LucideTv,
} from '@lucide/angular';
import { PeopleService } from '../../../../api';
import { HorizontalScroller } from '../../../shared/horizontal-scroller/horizontal-scroller';
import { ItemCard } from '../../../shared/thumbnail/item-card';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { QuicklinkDirective } from 'ngx-quicklink';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { LoadError } from '../../../shared/load-error/load-error';

@Component({
    selector: 'streamhog-person-details',
    imports: [
        NgOptimizedImage,
        LucideCake,
        LucideMapPin,
        HorizontalScroller,
        ItemCard,
        RouterLink,
        QuicklinkDirective,
        LucideChevronRight,
        LucideClapperboard,
        LucideTv,
        DateFormatPipe,
        LucideSkull,
        LoadError,
    ],
    templateUrl: './person-details.html',
    styleUrl: './person-details.scss',
})
export class PersonDetails {
    private readonly overviewLimit = 320;

    route = inject(ActivatedRoute);
    peopleService = inject(PeopleService);

    personId = toSignal(this.route.params.pipe(map(params => +params['id'])));
    person = rxResource({
        params: () => ({ personId: this.personId() }),
        stream: ({ params }) => {
            return params.personId
                ? this.peopleService.getPersonDetails(params.personId)
                : of(null);
        },
    });

    constructor() {
        reloadOnItemActions(this.person);
    }

    overviewExpanded = signal(false);
    shouldTruncateOverview = computed(() => (this.person.value()?.overview?.length ?? 0) > this.overviewLimit);
    overview = computed(() => {
        const overview = this.person.value()?.overview;
        if (overview) {
            return this.shouldTruncateOverview() && !this.overviewExpanded()
                ? `${overview.slice(0, this.overviewLimit).trimEnd()}…`
                : overview;
        } else {
            return null;
        }
    });

    protected readonly placeholder = 'person-placeholder.svg';
}
