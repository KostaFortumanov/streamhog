import { afterRenderEffect, Component, computed, ElementRef, input, signal, viewChild } from '@angular/core';
import { format, parseISO } from 'date-fns';
import uPlot from 'uplot';
import { StatisticsGrouping, WatchTimeBucketResponse } from '../../../../api';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { chartAxis, cssColor, mixColors } from '../../chart-theme';
import { CanvasChartOptions } from '../../models/canvas-chart-options';
import { ColoredTitle } from '../../models/colored-title';
import { WatchTimePipe } from '../../watch-time-pipe';
import { CanvasChart } from '../canvas-chart/canvas-chart';

const MINUTE = 60_000;
const HOUR = 60 * MINUTE;
const MAX_TOOLTIP_TITLES = 6;
const LABEL_WIDTH = 80;
const MAX_BAR_WIDTH = 32;
const MIN_BAR_SPACING = 24;
const SIDE_PADDING = 16;
const MAX_TICKS = 4;
const TICK_STEPS = [
    ...[1, 5, 10, 15, 30].map(it => it * MINUTE),
    ...[1, 2, 5, 10, 20, 50, 100, 200, 500, 1000].map(it => it * HOUR),
];
const WEEKS_IN_YEAR = 53;
const DIMMED_COLOR_AMOUNT = 0.2;

@Component({
    selector: 'streamhog-watch-time-chart',
    imports: [CanvasChart, DateFormatPipe, WatchTimePipe],
    templateUrl: './watch-time-chart.html',
    styleUrl: './watch-time-chart.scss',
})
export class WatchTimeChart {
    private scroller = viewChild.required<ElementRef<HTMLElement>>('scroller');

    timeline = input.required<WatchTimeBucketResponse[]>();
    grouping = input.required<StatisticsGrouping>();
    titles = input.required<ColoredTitle[]>();
    highlightedId = input<string>();

    hoveredIndex = signal<number | undefined>(undefined);

    groupName = computed(() => this.grouping().toLowerCase());
    dateFormat = computed(() => this.grouping() === 'MONTH' ? 'MMM yyyy' : 'MMM d, yyyy');
    private axisFormat = computed(() =>
        this.grouping() === 'MONTH' || this.timeline().length > WEEKS_IN_YEAR && this.grouping() === 'WEEK'
            ? 'MMM yyyy'
            : 'MMM d');
    highest = computed(() => Math.max(0, ...this.timeline().map(it => it.watchedMillis)));
    minWidth = computed(() => this.timeline().length * MIN_BAR_SPACING + 2 * SIDE_PADDING);
    top = computed(() => Math.max(this.highest(), MINUTE));
    ticks = computed(() => {
        const step = TICK_STEPS.find(it => this.top() / it <= MAX_TICKS) ?? TICK_STEPS.at(-1)!;
        return Array.from({ length: Math.floor(this.top() / step) + 1 }, (_, index) => index * step);
    });
    titlesById = computed(() => new Map(this.titles().map(it => [it.id, it])));
    private layers = computed(() => [...this.titles()].reverse());
    data = computed<uPlot.AlignedData>(() => {
        const layers = this.layers();
        const stacks = this.timeline().map(({ titles }) => {
            const watched = new Map(titles.map(it => [it.titleId, it.watchedMillis]));
            let height = 0;
            return layers.reduceRight<(number | null)[]>((heights, { id }, layer) => {
                const watchedMillis = watched.get(id);
                heights[layer] = watchedMillis ? height += watchedMillis : null;
                return heights;
            }, []);
        });
        return [
            stacks.map((_, index) => index),
            ...layers.map((_, layer) => stacks.map(heights => heights[layer])),
        ];
    });
    options = computed<CanvasChartOptions>(() => {
        const timeline = this.timeline();
        const axisFormat = this.axisFormat();
        const top = this.top();
        const ticks = this.ticks();
        const gap = cssColor('--bg-secondary');
        const highlighted = this.titlesById().get(this.highlightedId() ?? '');
        return {
            padding: [8, SIDE_PADDING, 0, SIDE_PADDING],
            cursor: { points: { show: false } },
            scales: {
                x: { time: false, range: () => [-0.5, timeline.length - 0.5] },
                y: { range: () => [0, top] },
            },
            axes: [
                chartAxis({
                    grid: { show: false },
                    size: 24,
                    splits: chart => {
                        const labels = Math.max(1, Math.floor(chart.over.clientWidth / LABEL_WIDTH));
                        const step = Math.max(1, Math.ceil(timeline.length / labels));
                        return timeline.map((_, index) => index).filter(index => index % step === 0);
                    },
                    values: (_, splits) => splits.map(it => format(parseISO(timeline[it].start), axisFormat)),
                }),
                chartAxis({ size: 0, splits: () => ticks, values: () => [] }),
            ],
            series: [
                {},
                ...this.layers().map(({ id, color }) => ({
                    fill: !highlighted || id === highlighted.id ? color : mixColors(color, gap, DIMMED_COLOR_AMOUNT),
                    stroke: gap,
                    width: 1,
                    points: { show: false },
                    paths: uPlot.paths.bars!({ size: [0.8, MAX_BAR_WIDTH] }),
                })),
            ],
        };
    });
    hovered = computed(() => {
        const index = this.hoveredIndex();
        const bucket = index === undefined ? undefined : this.timeline()[index];
        return bucket && {
            ...bucket,
            titles: bucket.titles.slice(0, MAX_TOOLTIP_TITLES).map(({ titleId, watchedMillis }) => ({
                id: titleId,
                name: this.titlesById().get(titleId)?.title,
                color: this.titlesById().get(titleId)?.color,
                watchedMillis,
            })),
            hiddenTitles: Math.max(0, bucket.titles.length - MAX_TOOLTIP_TITLES),
        };
    });

    constructor() {
        afterRenderEffect(() => {
            this.timeline();
            const scroller = this.scroller().nativeElement;
            scroller.scrollLeft = scroller.scrollWidth;
        });
    }
}
