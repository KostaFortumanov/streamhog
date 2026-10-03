import { Component, output } from '@angular/core';
import { LucideMenu } from '@lucide/angular';
import { UserMenu } from '../user-menu/user-menu';
import { NgOptimizedImage } from '@angular/common';

@Component({
    selector: 'streamhog-nav-bar',
    imports: [
        UserMenu,
        NgOptimizedImage,
        LucideMenu,
    ],
    templateUrl: './nav-bar.html',
    styleUrl: './nav-bar.scss',
})
export class NavBar {
    toggleSidebar = output();
}
