import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ItemCard } from '../thumbnail/item-card';
import { DateFormatPipe } from '../pipes/date-format-pipe';

@Component({
    selector: 'streamhog-episode-row',
    imports: [
        ItemCard,
        DateFormatPipe,
        RouterLink,
    ],
    templateUrl: './episode-row.html',
    styleUrl: './episode-row.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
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
}
