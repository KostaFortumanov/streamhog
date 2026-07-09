import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { map, of, startWith } from 'rxjs';
import { LibraryService } from '../../../../api';
import { ItemCard } from '../../../shared/thumbnail/item-card';

@Component({
    selector: 'streamhog-library',
    imports: [ItemCard],
    templateUrl: './library.html',
    styleUrl: './library.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Library {
    route = inject(ActivatedRoute);
    libraryService = inject(LibraryService);

    slug = toSignal(this.route.params.pipe(map((p) => p['slug'])));

    items = rxResource({
        params: () => ({ slug: this.slug() }),
        stream: ({ params }) => params.slug
            ? this.libraryService.findLibraryItems(params.slug).pipe(startWith(undefined))
            : of([]),
    });
}
