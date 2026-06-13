import { ChangeDetectionStrategy, Component } from '@angular/core';
import { LucideLoaderCircle } from '@lucide/angular';

@Component({
    selector: 'streamhog-loading',
    imports: [
        LucideLoaderCircle,
    ],
    templateUrl: './loading.html',
    styleUrl: './loading.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Loading {

}
