import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of } from 'rxjs';
import { LibraryService } from '../../../../api';
import { ItemCard } from '../../../shared/thumbnail/item-card';
import { reloadOnItemActions } from '../../../shared/item-actions/reload-on-item-actions';
import { staleWhileReloading } from '../../../shared/item-actions/stale-while-reloading';

@Component({
    selector: 'streamhog-library',
    imports: [ItemCard],
    templateUrl: './library.html',
    styleUrl: './library.scss',
})
export class Library {
    route = inject(ActivatedRoute);
    libraryService = inject(LibraryService);

    slug = toSignal(this.route.params.pipe(map((p) => p['slug'])));

    private load = staleWhileReloading();
    items = rxResource({
        params: () => ({ slug: this.slug() }),
        stream: ({ params }) => params.slug
            ? this.load(params, this.libraryService.findLibraryItems(params.slug))
            : of([]),
    });

    constructor() {
        reloadOnItemActions(this.items);
    }
}
