import { booleanAttribute, Component, input } from '@angular/core';
import { LucideLoaderCircle } from '@lucide/angular';

@Component({
    selector: 'streamhog-loading',
    imports: [
        LucideLoaderCircle,
    ],
    templateUrl: './loading.html',
    styleUrl: './loading.scss',
})
export class Loading {
    inline = input(false, { transform: booleanAttribute });
}
