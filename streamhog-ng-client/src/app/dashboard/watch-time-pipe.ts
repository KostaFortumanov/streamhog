import { Pipe, PipeTransform } from '@angular/core';

const MINUTE = 60_000;

@Pipe({ name: 'watchTime' })
export class WatchTimePipe implements PipeTransform {

    transform(millis: number): string {
        const minutes = Math.round(millis / MINUTE);
        if (millis > 0 && minutes === 0) {
            return '< 1 min';
        }
        const hours = Math.floor(minutes / 60);
        if (hours === 0) {
            return `${minutes} min`;
        }
        return hours >= 100 || minutes % 60 === 0
            ? `${hours.toLocaleString('en')} h`
            : `${hours} h ${minutes % 60} min`;
    }
}
