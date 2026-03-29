import { ChangeDetectionStrategy, Component, output } from '@angular/core';
import { LucideCircleUserRound, LucideMenu } from '@lucide/angular';
import { NgOptimizedImage } from '@angular/common';

@Component({
    selector: 'streamhog-nav-bar',
    imports: [
        LucideCircleUserRound,
        NgOptimizedImage,
        LucideMenu,
    ],
    templateUrl: './nav-bar.html',
    styleUrl: './nav-bar.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NavBar {
    toggleSidebar = output();
}
