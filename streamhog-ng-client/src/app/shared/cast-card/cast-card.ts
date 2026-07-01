import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
    selector: 'streamhog-cast-card',
    imports: [
        NgOptimizedImage,
        RouterLink,
    ],
    templateUrl: './cast-card.html',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CastCard {
    personId = input.required<number>();
    name = input.required<string>();
    character = input<string | null>(null);
    image = input<string | null | undefined>(null);

    personLink = computed(() => `/person/${this.personId()}`);

    protected readonly placeholder = 'person-placeholder.svg';
}
