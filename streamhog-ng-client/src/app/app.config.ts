import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { provideStreamHogApiClient } from '../api';

export const appConfig: ApplicationConfig = {
    providers: [
        provideBrowserGlobalErrorListeners(),
        provideRouter(routes),
        provideStreamHogApiClient({
            basePath: '',
            interceptors: [
                // TODO auth token interceptor
            ],
        }),
    ],
};
