import { Component, output } from '@angular/core';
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
})
export class NavBar {
    toggleSidebar = output();
}
