import { ApplicationConfig, isDevMode, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withPreloading } from '@angular/router';

import { routes } from './app.routes';
import { provideStreamHogApiClient } from '../api';
import { quicklinkProviders, QuicklinkStrategy } from 'ngx-quicklink';
import { provideServiceWorker } from '@angular/service-worker';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { authTokenInterceptor } from './interceptor/auth-token-interceptor';

export const appConfig: ApplicationConfig = {
    providers: [
        provideBrowserGlobalErrorListeners(),
        quicklinkProviders,
        provideRouter(routes, withPreloading(QuicklinkStrategy)),
        provideHttpClient(withInterceptors([
            authTokenInterceptor,
            // TODO error interceptor
        ])),
        provideStreamHogApiClient({ basePath: '' }),
        provideServiceWorker('ngsw-worker.js', {
            enabled: !isDevMode(),
            registrationStrategy: 'registerWhenStable:30000',
        }),
    ],
};
