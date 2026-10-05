import { HttpErrorResponse } from '@angular/common/http';

const MESSAGE_STATUSES = [400, 502];

export function errorMessage(error: HttpErrorResponse, fallback: string): string {
    return MESSAGE_STATUSES.includes(error.status) && typeof error.error?.message === 'string'
        ? error.error.message
        : fallback;
}
