import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { HomeCarousel } from './components/home-carousel/home-carousel';
import { ItemCard } from '../shared/thumbnail/item-card';
import { HorizontalScroller } from '../shared/horizontal-scroller/horizontal-scroller';
import { LibraryService, VideoService } from '../../api';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
    selector: 'streamhog-home',
    imports: [
        HomeCarousel,
        ItemCard,
        HorizontalScroller,
    ],
    templateUrl: './home.html',
    styleUrl: './home.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Home {
    libraryService = inject(LibraryService);
    videoService = inject(VideoService);

    featured = toSignal(this.libraryService.findFeaturedItems(), { initialValue: [] });
    libraries = toSignal(this.libraryService.findAll(), { initialValue: [] });
    continueWatching = toSignal(this.videoService.findContinueWatching(), { initialValue: [] });
    nextUp = toSignal(this.videoService.findNextUp(), { initialValue: [] });
    recentlyAddedSections = toSignal(this.libraryService.findRecentlyAdded(), { initialValue: [] });
}
