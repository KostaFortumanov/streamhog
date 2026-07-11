import { Component, computed, input } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { RouterLink } from '@angular/router';
import { QuicklinkDirective } from 'ngx-quicklink';

@Component({
    selector: 'streamhog-cast-card',
    imports: [
        NgOptimizedImage,
        RouterLink,
        QuicklinkDirective,
    ],
    templateUrl: './cast-card.html',
})
export class CastCard {
    personId = input.required<number>();
    name = input.required<string>();
    character = input<string | null>(null);
    image = input<string | null | undefined>(null);

    personLink = computed(() => `/person/${this.personId()}`);

    protected readonly placeholder = 'person-placeholder.svg';
}
