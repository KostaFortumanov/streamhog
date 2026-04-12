import { Injectable } from '@angular/core';

type Keys = 'AUTH_TOKEN';

@Injectable({
    providedIn: 'root',
})
export class LocalStorageService {

    getItem(key: Keys): string | null {
        return localStorage.getItem(key);
    }

    setItem(key: Keys, value: string) {
        localStorage.setItem(key, value);
    }
}
