import { HttpErrorResponse } from '@angular/common/http';

export function errorMessage(error: HttpErrorResponse, fallback: string): string {
    return error.status === 400 && typeof error.error?.message === 'string' ? error.error.message : fallback;
}
