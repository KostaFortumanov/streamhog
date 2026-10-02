import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ItemCard } from '../thumbnail/item-card';
import { DateFormatPipe } from '../pipes/date-format-pipe';
import { QuicklinkDirective } from 'ngx-quicklink';
import { ItemActionTarget } from '../item-actions/item-action-target';

@Component({
    selector: 'streamhog-episode-row',
    imports: [
        ItemCard,
        DateFormatPipe,
        RouterLink,
        QuicklinkDirective,
    ],
    templateUrl: './episode-row.html',
    styleUrl: './episode-row.scss',
})
export class EpisodeRow {
    image = input<string | null | undefined>(null);
    title = input.required<string>();
    overview = input<string | null>(null);
    date = input<string | null>(null);
    duration = input<string | null>(null);
    progress = input<number>(0);
    watched = input(false);

    mediaLink = input<string | null>(null);
    playLink = input<string | null>(null);

    mediaItemId = input<number | null>(null);

    actionTarget = computed<ItemActionTarget | null>(() => {
        const mediaItemId = this.mediaItemId();
        return mediaItemId != null ? { type: 'EPISODE', id: mediaItemId } : null;
    });
}
