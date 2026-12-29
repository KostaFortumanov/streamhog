import uPlot from 'uplot';

export type CanvasChartOptions = Omit<uPlot.Options, 'width' | 'height'>;
