import { Pipe, PipeTransform } from '@angular/core';
import { format, parseISO } from 'date-fns';

@Pipe({ name: 'dateFormat' })
export class DateFormatPipe implements PipeTransform {

    transform(value: Date | string | undefined | null, ...args: any[]): string {
        if (!value) {
            return '';
        } else {
            const date = typeof value === 'string' ? parseISO(value) : value;
            return format(date, args[0]);
        }
    }
}
