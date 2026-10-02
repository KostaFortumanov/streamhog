import { Component, inject } from '@angular/core';
import { HomeCarousel } from './components/home-carousel/home-carousel';
import { ItemCard } from '../shared/thumbnail/item-card';
import { HorizontalScroller } from '../shared/horizontal-scroller/horizontal-scroller';
import { LibraryService, VideoService } from '../../api';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { Observable, switchMap } from 'rxjs';
import { ItemActionsService } from '../shared/item-actions/item-actions.service';

@Component({
    selector: 'streamhog-home',
    imports: [
        HomeCarousel,
        ItemCard,
        HorizontalScroller,
    ],
    templateUrl: './home.html',
    styleUrl: './home.scss',
})
export class Home {
    libraryService = inject(LibraryService);
    videoService = inject(VideoService);

    private actionsVersion = toObservable(inject(ItemActionsService).version);

    featured = this.loadOnItemActions(() => this.libraryService.findFeaturedItems());
    libraries = this.loadOnItemActions(() => this.libraryService.findAll());
    continueWatching = this.loadOnItemActions(() => this.videoService.findContinueWatching());
    nextUp = this.loadOnItemActions(() => this.videoService.findNextUp());
    recentlyAddedSections = this.loadOnItemActions(() => this.libraryService.findRecentlyAdded());

    private loadOnItemActions<T>(load: () => Observable<T[]>) {
        return toSignal(this.actionsVersion.pipe(switchMap(load)), { initialValue: [] as T[] });
    }
}
