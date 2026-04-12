import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { LocalStorageService } from '../service/local-storage.service';

export const authTokenInterceptor: HttpInterceptorFn = (req, next) => {
    const token = inject(LocalStorageService).getItem('AUTH_TOKEN');

    if (token) {
        return next(req.clone({
            setHeaders: {
                Authorization: `Bearer ${ token }`,
            },
        }));
    } else {
        return next(req);
    }
};
