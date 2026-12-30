import { Component, computed, input, output } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { LucideCircleExclamationPoint, LucideSearchX } from '@lucide/angular';

@Component({
    selector: 'streamhog-load-error',
    imports: [RouterLink, LucideCircleExclamationPoint, LucideSearchX],
    templateUrl: './load-error.html',
    styleUrl: './load-error.scss',
})
export class LoadError {
    item = input.required<string>();
    error = input<Error | undefined>(undefined);

    retry = output<void>();

    notFound = computed(() => {
        const error = this.error();
        const cause = error instanceof HttpErrorResponse ? error : error?.cause;
        return !error || (cause instanceof HttpErrorResponse && cause.status === 404);
    });
}
