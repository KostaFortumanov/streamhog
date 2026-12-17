export type ImageType = 'POSTER' | 'BACKDROP' | 'THUMBNAIL' | 'LOGO';
export type ApiActionTarget = 'LIBRARY' | 'TV_SHOW' | 'SEASON' | 'MEDIA_ITEM';

export interface ItemActionTarget {
    type: 'LIBRARY' | 'TV_SHOW' | 'SEASON' | 'MOVIE' | 'EPISODE';
    id: number;
    customImage?: boolean;
}

export interface IdentifySearch {
    title: string;
    year?: number;
    tmdbId: string;
    imdbId: string;
}

export const IMAGE_TYPE_LABELS: Record<ImageType, string> = {
    POSTER: 'Poster',
    BACKDROP: 'Backdrop',
    THUMBNAIL: 'Thumbnail',
    LOGO: 'Logo',
};

export function apiActionTarget(target: ItemActionTarget): ApiActionTarget {
    switch (target.type) {
        case 'MOVIE':
        case 'EPISODE':
            return 'MEDIA_ITEM';
        default:
            return target.type;
    }
}

export function canMarkWatched(target: ItemActionTarget): boolean {
    return target.type !== 'LIBRARY';
}

export function supportsExternalImages(target: ItemActionTarget): boolean {
    return target.type !== 'LIBRARY';
}

export function supportsMetadataEdit(target: ItemActionTarget): boolean {
    return target.type !== 'LIBRARY';
}

export function supportsIdentify(target: ItemActionTarget): boolean {
    return target.type === 'MOVIE' || target.type === 'TV_SHOW';
}

export function supportsSubtitles(target: ItemActionTarget): boolean {
    return target.type === 'MOVIE' || target.type === 'EPISODE';
}

export function allowedImageTypes(target: ItemActionTarget): ImageType[] {
    switch (target.type) {
        case 'LIBRARY':
        case 'EPISODE':
            return ['THUMBNAIL'];
        case 'SEASON':
            return ['POSTER'];
        case 'MOVIE':
        case 'TV_SHOW':
            return ['POSTER', 'BACKDROP', 'THUMBNAIL', 'LOGO'];
    }
}

export function targetKey(target: ItemActionTarget | null | undefined): string | null {
    return target ? `${target.type}:${target.id}` : null;
}
