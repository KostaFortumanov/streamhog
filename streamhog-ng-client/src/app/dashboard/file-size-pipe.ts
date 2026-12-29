import { Pipe, PipeTransform } from '@angular/core';

const UNITS = ['B', 'KB', 'MB', 'GB', 'TB', 'PB'];

@Pipe({ name: 'fileSize' })
export class FileSizePipe implements PipeTransform {

    transform(bytes: number): string {
        const exponent = bytes < 1 ? 0 : Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), UNITS.length - 1);
        const value = bytes / 1024 ** exponent;
        return `${value.toFixed(exponent > 0 && value < 100 ? 1 : 0)} ${UNITS[exponent]}`;
    }
}
