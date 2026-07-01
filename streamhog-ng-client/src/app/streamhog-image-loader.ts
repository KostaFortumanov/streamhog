import { ImageLoader, ImageLoaderConfig } from '@angular/common';

export const streamHogImageLoader: ImageLoader = (config: ImageLoaderConfig): string => {
    let queryParams = [];
    if (config.width) {
        queryParams.push(`width=${config.width}`);
    }
    if (config.height) {
        queryParams.push(`height=${config.height}`);
    }
    const join = config.src.includes('?') ? '&' : '?';
    return `${config.src}${join}${queryParams.join('&')}`;
};
