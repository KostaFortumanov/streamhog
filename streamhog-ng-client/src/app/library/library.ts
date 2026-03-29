import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';

@Component({
    selector: 'streamhog-library',
    imports: [],
    templateUrl: './library.html',
    styleUrl: './library.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Library {
    route = inject(ActivatedRoute);

    slug = toSignal(this.route.params.pipe(map((p) => p['slug'])));
}
