import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Toasts } from './layout/toasts/toasts';

@Component({
    selector: 'app-root',
    imports: [RouterOutlet, Toasts],
    template: `
        <streamhog-toasts/>
        <router-outlet/>
    `,
    styleUrl: './app.scss',
})
export class App {
}
