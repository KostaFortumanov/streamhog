import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ScrollPositionService {
    private readonly maxEntries = 200;
    private readonly positions = new Map<string, ScrollPosition>();

    get(key: string): ScrollPosition | undefined {
        return this.positions.get(key);
    }

    set(key: string, pos: ScrollPosition): void {
        if (this.positions.has(key)) {
            this.positions.delete(key);
        }
        this.positions.set(key, pos);

        if (this.positions.size > this.maxEntries) {
            const oldest = this.positions.keys().next().value;
            if (oldest !== undefined) {
                this.positions.delete(oldest);
            }
        }
    }
}

export interface ScrollPosition {
    top: number;
    left: number;
}
