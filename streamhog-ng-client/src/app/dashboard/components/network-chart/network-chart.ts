import { booleanAttribute, Component, input } from '@angular/core';
import { bitrateLabel } from '../../../shared/playback/playback-labels';
import { UsagePoint } from '../../models/usage-point';
import { UsageChart } from '../usage-chart/usage-chart';

@Component({
    selector: 'streamhog-network-chart',
    imports: [UsageChart],
    template: `
        <streamhog-usage-chart [compact]="compact()" [label]="label()" [points]="points()"
                               [historyMillis]="historyMillis()" [format]="bitrate"
                               [averaged]="averaged()" [currentAverageMillis]="15_000" [minScale]="1_000_000"/>
    `,
    styles: ':host { display: block; }',
})
export class NetworkChart {
    points = input.required<UsagePoint[]>();
    historyMillis = input.required<number>();
    label = input.required<string>();
    averaged = input.required<boolean>();
    compact = input(false, { transform: booleanAttribute });

    protected readonly bitrate = bitrateLabel;
}
