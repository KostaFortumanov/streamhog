import {
    ChangeDetectionStrategy,
    Component,
    computed,
    ElementRef,
    input,
    output,
    signal,
    viewChild,
} from '@angular/core';

@Component({
    selector: 'streamhog-range-input',
    imports: [],
    templateUrl: './range-input.html',
    styleUrl: './range-input.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RangeInput {

    value = input(0);
    max = input(100);

    hoverFormat = input((amount: number) => Math.floor(amount).toString());
    hoverPercent = signal<number | null>(null);
    hoverAmount = computed(() => {
        const percent = this.hoverPercent() ?? 0;
        const amount = percent * this.max() / 100;
        return this.hoverFormat()(amount);
    });
    progressPercent = computed(() => this.value() / this.max() * 100);

    trackRef = viewChild.required<ElementRef<HTMLDivElement>>('track');

    change = output<number>();

    dragging = false;

    onPointerDown(event: PointerEvent) {
        this.dragging = true;
        const percent = this.getPercent(event);
        (event.target as HTMLElement).setPointerCapture(event.pointerId);

        this.emitChange(percent);
    }

    onPointerMove(event: PointerEvent) {
        const percent = this.getPercent(event);
        this.hoverPercent.set(percent * 100);

        if (this.dragging) {
            this.emitChange(percent);
        }
    }

    onPointerUp() {
        this.dragging = false;
    }

    onPointerLeave() {
        if (!this.dragging) {
            this.hoverPercent.set(null);
        }
    }

    emitChange(percent: number) {
        this.change.emit(percent * this.max());
    }

    private getPercent(event: PointerEvent): number {
        const rect = this.trackRef().nativeElement.getBoundingClientRect();
        return Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
    }
}
