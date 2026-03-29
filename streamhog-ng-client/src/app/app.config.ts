import { ApplicationConfig, isDevMode, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withPreloading } from '@angular/router';

import { routes } from './app.routes';
import { provideStreamHogApiClient } from '../api';
import { quicklinkProviders, QuicklinkStrategy } from 'ngx-quicklink';
import { provideServiceWorker } from '@angular/service-worker';

export const appConfig: ApplicationConfig = {
    providers: [
        provideBrowserGlobalErrorListeners(),
        quicklinkProviders,
        provideRouter(routes, withPreloading(QuicklinkStrategy)),
        provideStreamHogApiClient({
            basePath: '',
            interceptors: [
                // TODO auth token interceptor
            ],
        }),
        provideServiceWorker('ngsw-worker.js', {
            enabled: !isDevMode(),
            registrationStrategy: 'registerWhenStable:30000',
        }),
    ],
};
