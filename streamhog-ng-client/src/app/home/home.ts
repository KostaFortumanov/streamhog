import { AfterViewInit, ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
    selector: 'streamhog-home',
    imports: [],
    templateUrl: './home.html',
    styleUrl: './home.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Home implements AfterViewInit {

    ngAfterViewInit() {

        const slides = document.querySelectorAll('.carousel img');
        let i = 0;

        setInterval(() => {
            slides[i].classList.remove('active');
            i = (i + 1) % slides.length;
            slides[i].classList.add('active');
        }, 3000);
    }

    protected readonly console = console;
}
