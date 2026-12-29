import uPlot from 'uplot';

const AXIS_FONT = '11px Inter, system-ui, sans-serif';

/** Canvases can't use css variables. */
export function cssColor(variable: string): string {
    return getComputedStyle(document.documentElement).getPropertyValue(variable).trim();
}

/** Mixes two hex colors. Transparency would show the layers that are behind each other in a stacked chart. */
export function mixColors(color: string, background: string, amount: number): string {
    const channel = (hex: string, index: number) => parseInt(hex.slice(1 + index * 2, 3 + index * 2), 16);
    const mixed = [0, 1, 2].map(it => Math.round(channel(color, it) * amount + channel(background, it) * (1 - amount)));
    return `rgb(${mixed.join(', ')})`;
}

export function chartAxis(options: uPlot.Axis): uPlot.Axis {
    return {
        font: AXIS_FONT,
        stroke: cssColor('--text-subtext'),
        ticks: { show: false },
        grid: { stroke: cssColor('--bg-tertiary'), width: 1 },
        ...options,
    };
}
