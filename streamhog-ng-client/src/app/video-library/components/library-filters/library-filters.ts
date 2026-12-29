import { Component, computed, input, output, signal } from '@angular/core';
import { Params } from '@angular/router';
import {
    LucideArrowDownWideNarrow,
    LucideArrowUpNarrowWide,
    LucideSlidersHorizontal,
    LucideX,
} from '@lucide/angular';
import { LibraryFilterOptionsResponse, LibraryItemSort, WatchStatusFilter } from '../../../../api';
import { Select } from '../../../shared/select/select';
import { activeFilterCount, LibraryFilter } from './library-filter';

interface Option<T> {
    label: string;
    value: T;
}

const WATCH_STATUS_OPTIONS: Option<WatchStatusFilter>[] = [
    { label: 'All', value: 'ALL' },
    { label: 'Unwatched', value: 'UNWATCHED' },
    { label: 'In progress', value: 'IN_PROGRESS' },
    { label: 'Watched', value: 'WATCHED' },
];

const SORT_OPTIONS: Option<LibraryItemSort>[] = [
    { label: 'Title', value: 'TITLE' },
    { label: 'Release date', value: 'RELEASE_DATE' },
    { label: 'Date added', value: 'DATE_ADDED' },
    { label: 'Rating', value: 'RATING' },
    { label: 'Runtime', value: 'RUNTIME' },
];

const ANY_YEAR: Option<number | undefined> = { label: 'Any', value: undefined };

@Component({
    selector: 'streamhog-library-filters',
    imports: [
        Select,
        LucideArrowDownWideNarrow,
        LucideArrowUpNarrowWide,
        LucideSlidersHorizontal,
        LucideX,
    ],
    templateUrl: './library-filters.html',
    styleUrl: './library-filters.scss',
})
export class LibraryFilters {
    filter = input.required<LibraryFilter>();
    options = input<LibraryFilterOptionsResponse>();
    itemCount = input<number>();

    filterChange = output<Params>();

    filtersOpen = signal(false);

    watchStatusOptions = WATCH_STATUS_OPTIONS;
    watchStatus = computed(() => WATCH_STATUS_OPTIONS.find((o) => o.value === this.filter().watchStatus));

    sortOptions = computed(() => this.options()?.libraryType === 'TV_SHOWS'
        ? SORT_OPTIONS.filter((o) => o.value !== 'RUNTIME')
        : SORT_OPTIONS);
    sort = computed(() => SORT_OPTIONS.find((o) => o.value === this.filter().sort));

    yearOptions = computed<Option<number | undefined>[]>(() => {
        const options = this.options();
        if (options?.minYear == null || options.maxYear == null) {
            return [ANY_YEAR];
        }
        const years: Option<number | undefined>[] = [];
        for (let year = options.maxYear; year >= options.minYear; year--) {
            years.push({ label: String(year), value: year });
        }
        return [ANY_YEAR, ...years];
    });
    yearFrom = computed(() => this.yearOptions().find((o) => o.value === this.filter().yearFrom));
    yearTo = computed(() => this.yearOptions().find((o) => o.value === this.filter().yearTo));

    activeFilterCount = computed(() => activeFilterCount(this.filter()));

    setWatchStatus(option: Option<WatchStatusFilter>) {
        this.filterChange.emit({ watchStatus: option.value === 'ALL' ? null : option.value });
    }

    setSort(option: Option<LibraryItemSort>) {
        this.filterChange.emit({ sort: option.value === 'TITLE' ? null : option.value });
    }

    toggleDirection() {
        this.filterChange.emit({ direction: this.filter().direction === 'ASC' ? 'DESC' : null });
    }

    setYearFrom(option: Option<number | undefined>) {
        this.filterChange.emit({ yearFrom: option.value ?? null });
    }

    setYearTo(option: Option<number | undefined>) {
        this.filterChange.emit({ yearTo: option.value ?? null });
    }

    toggleGenre(genre: string) {
        this.filterChange.emit({ genres: this.toggled(this.filter().genres, genre) });
    }

    toggleParentalRating(rating: string) {
        this.filterChange.emit({ parentalRatings: this.toggled(this.filter().parentalRatings, rating) });
    }

    clearFilters() {
        this.filterChange.emit({ watchStatus: null, genres: null, parentalRatings: null, yearFrom: null, yearTo: null });
    }

    private toggled(values: string[], value: string): string[] | null {
        const result = values.includes(value) ? values.filter((v) => v !== value) : [...values, value];
        return result.length ? result : null;
    }
}
