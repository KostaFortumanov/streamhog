import { booleanAttribute, Component, computed, input, signal } from '@angular/core';
import { format as formatDate } from 'date-fns';
import uPlot from 'uplot';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { chartAxis, cssColor } from '../../chart-theme';
import { CanvasChartOptions } from '../../models/canvas-chart-options';
import { UsagePoint } from '../../models/usage-point';
import { CanvasChart } from '../canvas-chart/canvas-chart';

const AVERAGE_MILLIS = 30_000;

@Component({
    selector: 'streamhog-usage-chart',
    imports: [CanvasChart, DateFormatPipe],
    templateUrl: './usage-chart.html',
    styleUrl: './usage-chart.scss',
    host: { '[class.compact]': 'compact()' },
})
export class UsageChart {
    points = input.required<UsagePoint[]>();
    historyMillis = input.required<number>();
    label = input.required<string>();
    format = input.required<(value: number) => string>();
    max = input<number>();
    minScale = input(1);
    averaged = input.required<boolean>();
    currentAverageMillis = input(0);
    compact = input(false, { transform: booleanAttribute });

    protected readonly date = (millis: number) => new Date(millis);

    hoveredIndex = signal<number | undefined>(undefined);

    minutes = computed(() => Math.round(this.historyMillis() / 60_000));
    peak = computed(() => Math.max(0, ...this.points().map(it => it.value)));
    private averages = computed(() => this.points().map(({ timeMillis }) => ({
        timeMillis,
        value: this.average(timeMillis, this.averaged() ? AVERAGE_MILLIS : 0),
    })));
    current = computed(() => {
        const latest = this.points().at(-1);
        return latest ? this.average(latest.timeMillis, this.averaged() ? AVERAGE_MILLIS : this.currentAverageMillis()) : 0;
    });
    scale = computed(() => {
        const max = this.max();
        if (max) {
            return max;
        }
        const highest = Math.max(this.minScale(), ...this.averages().map(it => it.value));
        const magnitude = 10 ** Math.floor(Math.log10(highest));
        return [1, 2, 5, 10].map(it => it * magnitude).find(it => it >= highest)!;
    });
    data = computed<uPlot.AlignedData>(() => [
        this.averages().map(it => it.timeMillis / 1000),
        this.averages().map(it => it.value),
    ]);
    options = computed<CanvasChartOptions>(() => {
        const compact = this.compact();
        const format = this.format();
        const color = cssColor('--primary');
        return {
            padding: compact ? [2, 0, 1, 0] : [8, 0, 0, 0],
            scales: {
                x: {
                    range: () => {
                        const end = (this.points().at(-1)?.timeMillis ?? Date.now()) / 1000;
                        return [end - this.historyMillis() / 1000, end];
                    },
                },
                y: { range: () => [0, this.scale()] },
            },
            axes: compact ? [{ show: false }, { show: false }] : [
                chartAxis({
                    grid: { show: false },
                    size: 24,
                    space: 80,
                    values: (_, splits) => splits.map(it => formatDate(it * 1000, 'p')),
                }),
                chartAxis({
                    size: 70,
                    splits: () => [0, this.scale() / 2, this.scale()],
                    values: (_, splits) => splits.map(format),
                }),
            ],
            series: [{}, { stroke: color, fill: `${color}1f`, width: 2, points: { show: false } }],
        };
    });
    hovered = computed(() => {
        const index = this.hoveredIndex();
        return index === undefined ? undefined : this.averages()[index];
    });

    private average(timeMillis: number, averageMillis: number) {
        const samples = this.points().filter(it =>
            it.timeMillis === timeMillis || it.timeMillis < timeMillis && it.timeMillis > timeMillis - averageMillis);
        return samples.reduce((sum, it) => sum + it.value, 0) / samples.length;
    }
}
