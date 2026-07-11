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
import { PeopleService, PersonCreditResponse } from '../../../../api';
import { HorizontalScroller } from '../../../shared/horizontal-scroller/horizontal-scroller';
import { ItemCard } from '../../../shared/thumbnail/item-card';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';

@Component({
    selector: 'streamhog-person-details',
    imports: [
        NgOptimizedImage,
        LucideCake,
        LucideMapPin,
        HorizontalScroller,
        ItemCard,
        RouterLink,
        LucideChevronRight,
        LucideClapperboard,
        LucideTv,
        DateFormatPipe,
        LucideSkull,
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

    episodeCountLabel(credit: PersonCreditResponse): string | null {
        if (!credit.count) {
            return null;
        }
        return credit.count === 1 ? '1 episode' : `${credit.count} episodes`;
    }

    protected readonly placeholder = 'person-placeholder.svg';
}
