import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute, Params, Router } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { LibraryService } from '../../../../api';
import { ItemCard } from '../../../shared/thumbnail/item-card';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { staleWhileReloading } from '../../../shared/item-actions/stale-while-reloading';
import { LibraryFilters } from '../../components/library-filters/library-filters';
import { activeFilterCount, parseLibraryFilter } from '../../components/library-filters/library-filter';
import { LoadError } from '../../../shared/load-error/load-error';

@Component({
    selector: 'streamhog-library',
    imports: [ItemCard, LibraryFilters, LoadError],
    templateUrl: './library.html',
    styleUrl: './library.scss',
})
export class Library {
    route = inject(ActivatedRoute);
    router = inject(Router);
    libraryService = inject(LibraryService);

    slug = toSignal(this.route.params.pipe(map((p) => p['slug'])));
    filter = toSignal(this.route.queryParamMap.pipe(map(parseLibraryFilter)), {
        initialValue: parseLibraryFilter(this.route.snapshot.queryParamMap),
    });
    hasActiveFilters = computed(() => activeFilterCount(this.filter()) > 0);

    private load = staleWhileReloading();
    items = rxResource({
        params: () => ({ slug: this.slug(), filter: this.filter() }),
        stream: ({ params }) => params.slug
            ? this.load(params, this.libraryService.findLibraryItems(
                params.slug,
                params.filter.watchStatus,
                params.filter.genres,
                params.filter.yearFrom,
                params.filter.yearTo,
                params.filter.parentalRatings,
                params.filter.sort,
                params.filter.direction,
            ))
            : of([]),
    });

    filterOptions = rxResource({
        params: () => ({ slug: this.slug() }),
        stream: ({ params }) => params.slug
            ? this.libraryService.findLibraryFilterOptions(params.slug)
            : of(undefined),
    });

    constructor() {
        reloadOnItemActions(this.items);
    }

    updateFilter(queryParams: Params) {
        this.router.navigate([], { queryParams, queryParamsHandling: 'merge', replaceUrl: true });
    }
}
