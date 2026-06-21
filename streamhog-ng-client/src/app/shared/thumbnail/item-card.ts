import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { LowerCasePipe, NgOptimizedImage } from '@angular/common';
import { RouterLink } from '@angular/router';
import { LucideCheck, LucideEllipsisVertical, LucidePlay } from '@lucide/angular';

@Component({
    selector: 'streamhog-item-card',
    imports: [
        NgOptimizedImage,
        RouterLink,
        LucidePlay,
        LucideCheck,
        LucideEllipsisVertical,
        LowerCasePipe,
    ],
    templateUrl: './item-card.html',
    styleUrl: './item-card.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ItemCard {
    image = input<string | undefined | null>(null);
    imageType = input<'THUMBNAIL' | 'POSTER'>('THUMBNAIL');
    overlayText = input<string | null>();
    text = input<string | null>(null);
    subText = input<string | null>(null);
    priority = input<boolean>(false);

    imageLink = input<string | null | undefined>(null);
    titleLink = input<string | null>(null);
    subTitleLink = input<string | null>(null);
    playLink = input<string | null>(null);

    progress = input<number>(0);
    watched = input(false);
    numItems = input(0);

    numItemsText = computed(() => this.numItems() > 99 ? '99+' : this.numItems());

    protected readonly placeholder = 'placeholder.svg';
}
