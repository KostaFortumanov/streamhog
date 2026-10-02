import { Component, computed, input, linkedSignal } from '@angular/core';
import { LowerCasePipe, NgOptimizedImage } from '@angular/common';
import { RouterLink } from '@angular/router';
import { LucideCheck, LucidePlay } from '@lucide/angular';
import { QuicklinkDirective } from 'ngx-quicklink';
import { ItemActions } from '../item-actions/item-actions';
import { ItemActionTarget, targetKey } from '../item-actions/item-action-target';

@Component({
    selector: 'streamhog-item-card',
    imports: [
        NgOptimizedImage,
        RouterLink,
        QuicklinkDirective,
        LucidePlay,
        LucideCheck,
        LowerCasePipe,
        ItemActions,
    ],
    templateUrl: './item-card.html',
    styleUrl: './item-card.scss',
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

    actionTarget = input<ItemActionTarget | null>(null);

    numItemsText = computed(() => this.numItems() > 99 ? '99+' : this.numItems());

    watchedState = linkedSignal({
        source: () => ({ watched: this.watched(), key: targetKey(this.actionTarget()) }),
        computation: source => source.watched,
    });

    protected readonly placeholder = 'placeholder.svg';
}
