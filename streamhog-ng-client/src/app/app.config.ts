import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withPreloading } from '@angular/router';

import { routes } from './app.routes';
import { provideStreamHogApiClient } from '../api';
import { quicklinkProviders, QuicklinkStrategy } from 'ngx-quicklink';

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
    ],
};
