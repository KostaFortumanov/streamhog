import { Component, computed, input } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { LibraryStatisticsResponse } from '../../../../api';
import { WatchTimePipe } from '../../watch-time-pipe';

@Component({
    selector: 'streamhog-library-statistics',
    imports: [DecimalPipe, WatchTimePipe],
    templateUrl: './library-statistics.html',
    styleUrl: './library-statistics.scss',
})
export class LibraryStatistics {
    statistics = input.required<LibraryStatisticsResponse>();

    counts = computed(() => {
        const { movies, tvShows, seasons, episodes, people } = this.statistics();
        return [
            { label: 'Movies', value: movies },
            { label: 'TV shows', value: tvShows },
            { label: 'Seasons', value: seasons },
            { label: 'Episodes', value: episodes },
            { label: 'People', value: people },
        ];
    });
}
