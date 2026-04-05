import { ChangeDetectionStrategy, Component, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { LucidePlay, LucideStar } from '@lucide/angular';
import { interval, startWith, Subject, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

@Component({
    selector: 'streamhog-home-carousel',
    imports: [
        NgOptimizedImage,
        LucideStar,
        LucidePlay,
    ],
    templateUrl: './home-carousel.html',
    styleUrl: './home-carousel.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HomeCarousel implements OnInit {
    destroyRef = inject(DestroyRef);
    autoplay$ = new Subject<void>();

    items = input<CarouselItem[]>([]);

    activeIndex = signal(0);
    duration = signal(5000);

    ngOnInit() {
        this.autoplay$.pipe(
            startWith(undefined),
            switchMap(() => interval(this.duration())),
            takeUntilDestroyed(this.destroyRef),
        ).subscribe(() => {
            this.activeIndex.update(it => (it + 1) % this.items().length);
        });
    }

    setActiveSlide(index: number) {
        if (this.activeIndex() !== index) {
            this.activeIndex.set(index);
            this.autoplay$.next();
        }
    }
}

// TODO replace with some response
export interface CarouselItem {
    id: number;
    backdrop: string;
    title: string;
    duration: string;
    year: string | null;
    logo: string | null;
    rating: string | null;
}
