import { ClientSettingsResponse } from '../../api';

export type SubtitleStyleSettings = Pick<ClientSettingsResponse,
    'subtitleFontSize' | 'subtitleTextColor' | 'subtitleBackgroundColor' | 'subtitleBackgroundOpacity' | 'subtitleEdgeStyle'>;

const FONT_SCALES: Record<SubtitleStyleSettings['subtitleFontSize'], number> = {
    SMALL: 0.8,
    MEDIUM: 1,
    LARGE: 1.3,
    EXTRA_LARGE: 1.6,
};

const EDGES: Record<SubtitleStyleSettings['subtitleEdgeStyle'], string> = {
    NONE: 'none',
    SHADOW: 'rgb(0, 0, 0) 0 0 7px',
    OUTLINE: '-1px -1px 0 #000, 1px -1px 0 #000, -1px 1px 0 #000, 1px 1px 0 #000, 0 0 3px #000',
};

export function subtitleStyleProperties(settings: SubtitleStyleSettings): Record<string, string> {
    const opacity = Math.min(100, Math.max(0, settings.subtitleBackgroundOpacity)) / 100;

    return {
        '--subtitle-scale': `${FONT_SCALES[settings.subtitleFontSize] ?? 1}`,
        '--subtitle-color': settings.subtitleTextColor,
        '--subtitle-background': `rgb(from ${settings.subtitleBackgroundColor} r g b / ${opacity})`,
        '--subtitle-edge': EDGES[settings.subtitleEdgeStyle] ?? EDGES.SHADOW,
    };
}
