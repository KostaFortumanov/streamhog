import {
    afterRenderEffect,
    Component,
    computed,
    ElementRef,
    inject,
    input,
    model,
    signal,
    untracked,
    viewChild,
    ViewEncapsulation,
} from '@angular/core';
import uPlot from 'uplot';
import { CanvasChartOptions } from '../../models/canvas-chart-options';

@Component({
    selector: 'streamhog-canvas-chart',
    templateUrl: './canvas-chart.html',
    styleUrl: './canvas-chart.scss',
    // uPlot creates its own elements
    encapsulation: ViewEncapsulation.None,
    host: { '(document:pointerdown)': 'onDocumentPointerDown($event)' },
})
export class CanvasChart {
    private host = inject<ElementRef<HTMLElement>>(ElementRef);
    private plot = viewChild.required<ElementRef<HTMLElement>>('plot');

    options = input.required<CanvasChartOptions>();
    data = input.required<uPlot.AlignedData>();
    hoveredIndex = model<number>();

    private position = signal({ left: 0, start: 0, end: 0, flip: false });
    protected scrolls = signal(false);
    private chart?: uPlot;

    protected hovered = computed(() => this.hoveredIndex() === undefined ? undefined : this.position());

    constructor() {
        afterRenderEffect(onCleanup => {
            const options = this.options();
            const element = this.plot().nativeElement;
            // the scales of the options read signals, which only have to be applied together with new data
            const chart = untracked(() => this.create(options, element));
            const observer = new ResizeObserver(() => {
                chart.setSize(this.size(element));
                this.scrolls.set(element.clientWidth > this.host.nativeElement.parentElement!.clientWidth);
            });
            observer.observe(element);
            this.chart = chart;
            onCleanup(() => {
                observer.disconnect();
                chart.destroy();
                this.hoveredIndex.set(undefined);
            });
        });
        afterRenderEffect(() => {
            const data = this.data();
            untracked(() => this.chart?.setData(data));
        });
    }

    protected onPointerMove(event: PointerEvent) {
        if (!this.scrolls()) {
            this.showTouched(event);
        }
    }

    /** uPlot only handles mouse events. The value stays visible until something else is touched. */
    protected showTouched({ pointerType, clientX, clientY }: PointerEvent) {
        if (pointerType === 'mouse' || !this.chart) {
            return;
        }
        const { left, top, width, height } = this.chart.over.getBoundingClientRect();
        this.chart.setCursor({
            left: Math.min(Math.max(clientX - left, 0), width),
            top: Math.min(Math.max(clientY - top, 0), height),
        });
    }

    protected hideTouched() {
        this.chart?.setCursor({ left: -10, top: -10 });
    }

    protected onDocumentPointerDown({ pointerType, target }: PointerEvent) {
        if (pointerType !== 'mouse' && !this.host.nativeElement.contains(target as Node)) {
            this.hideTouched();
        }
    }

    private create(options: CanvasChartOptions, element: HTMLElement) {
        return new uPlot({
            legend: { show: false },
            ...options,
            ...this.size(element),
            cursor: { y: false, drag: { x: false, y: false }, ...options.cursor },
            hooks: { setCursor: [chart => this.updateHovered(chart)] },
        }, this.data(), element);
    }

    private updateHovered(chart: uPlot) {
        const { idx, left } = chart.cursor;
        if (idx == null || left == null || left < 0) {
            this.hoveredIndex.set(undefined);
            return;
        }
        const visible = this.host.nativeElement.parentElement!.getBoundingClientRect();
        const start = visible.left - this.host.nativeElement.getBoundingClientRect().left;
        const x = chart.over.offsetLeft + left;
        this.position.set({
            left: x,
            start,
            end: start + visible.width,
            flip: x - start > visible.width / 2,
        });
        this.hoveredIndex.set(idx);
    }

    private size({ clientWidth, clientHeight }: HTMLElement) {
        return { width: clientWidth, height: clientHeight };
    }
}
