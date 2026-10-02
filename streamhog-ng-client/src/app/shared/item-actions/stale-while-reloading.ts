import { Observable, startWith } from 'rxjs';

export function staleWhileReloading() {
    let lastKey: string | undefined;

    return <T>(key: unknown, source: Observable<T>, onKeyChange?: () => void): Observable<T | undefined> => {
        const serializedKey = JSON.stringify(key);
        if (serializedKey === lastKey) {
            return source;
        }

        lastKey = serializedKey;
        onKeyChange?.();
        return source.pipe(startWith(undefined));
    };
}
