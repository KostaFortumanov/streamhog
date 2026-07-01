import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';

@Component({
    selector: 'streamhog-backdrop',
    imports: [
        NgOptimizedImage,
    ],
    templateUrl: './backdrop.html',
    styleUrl: './backdrop.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Backdrop {
    backdropUrl = input<string | null | undefined>();

    protected readonly placeholder = 'placeholder.svg';
}
