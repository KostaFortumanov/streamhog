import { ApplicationConfig, isDevMode, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withPreloading } from '@angular/router';

import { routes } from './app.routes';
import { provideStreamHogApiClient } from '../api';
import { quicklinkProviders, QuicklinkStrategy } from 'ngx-quicklink';
import { provideServiceWorker } from '@angular/service-worker';
import { provideHttpClient, withInterceptors, withXhr } from '@angular/common/http';
import { IMAGE_LOADER } from '@angular/common';
import { streamHogImageLoader } from './streamhog-image-loader';
import { unauthorizedInterceptor } from './service/unauthorized.interceptor';

export const appConfig: ApplicationConfig = {
    providers: [
        provideBrowserGlobalErrorListeners(),
        quicklinkProviders,
        provideRouter(routes, withPreloading(QuicklinkStrategy)),
        provideHttpClient(withXhr(), withInterceptors([unauthorizedInterceptor])),
        provideStreamHogApiClient({ basePath: '' }),
        provideServiceWorker('ngsw-worker.js', {
            enabled: !isDevMode(),
            registrationStrategy: 'registerWhenStable:30000',
        }),
        {
            provide: IMAGE_LOADER,
            useValue: streamHogImageLoader,
        },
    ],
};
