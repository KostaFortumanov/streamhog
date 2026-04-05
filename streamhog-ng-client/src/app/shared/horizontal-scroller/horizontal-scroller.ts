import {
    AfterViewInit,
    ChangeDetectionStrategy,
    Component,
    ElementRef,
    input,
    OnDestroy,
    signal,
    viewChild,
} from '@angular/core';
import { LucideArrowLeft, LucideArrowRight } from '@lucide/angular';

@Component({
    selector: 'streamhog-horizontal-scroller',
    imports: [
        LucideArrowLeft,
        LucideArrowRight,
    ],
    templateUrl: './horizontal-scroller.html',
    styleUrl: './horizontal-scroller.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HorizontalScroller implements AfterViewInit, OnDestroy {
    scroller = viewChild.required<ElementRef<HTMLElement>>('scroller');

    header = input<string | null>(null);
    hasScroll = signal(false);
    canScrollLeft = signal(false);
    canScrollRight = signal(false);

    resizeObserver: ResizeObserver | undefined;

    ngAfterViewInit() {
        this.resizeObserver = new ResizeObserver(() => this.updateScrollState());
        this.resizeObserver.observe(this.scroller().nativeElement);
    }

    ngOnDestroy() {
        this.resizeObserver?.disconnect();
    }

    scroll(direction: 'left' | 'right') {
        const scroller = this.scroller().nativeElement;
        const items = [...scroller.children] as HTMLElement[];
        if (items.length == 0) {
            return;
        }

        const scrollerRect = scroller.getBoundingClientRect();

        const fullyVisible = items.map((item) => {
            const rect = item.getBoundingClientRect();
            return rect.left >= scrollerRect.left && rect.right <= scrollerRect.right;
        });
        const numFullyVisible = fullyVisible.reduce((acc, it) => acc + (it ? 1 : 0), 0) || 1;
        const firstVisible = fullyVisible.indexOf(true);

        const targetIndex = direction == 'left'
            ? Math.max(0, firstVisible - numFullyVisible)
            : Math.min(firstVisible + numFullyVisible, items.length - 1);

        items[targetIndex].scrollIntoView({ behavior: 'smooth', inline: 'start', block: 'nearest' });

    }

    updateScrollState() {
        const scroller = this.scroller().nativeElement;
        const maxScrollLeft = scroller.scrollWidth - scroller.clientWidth;

        this.hasScroll.set(maxScrollLeft > 1);
        this.canScrollLeft.set(scroller.scrollLeft > 1);
        this.canScrollRight.set(scroller.scrollLeft < maxScrollLeft - 1);
    }
}

