import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import {
    LucideArrowLeftToLine,
    LucideArrowRightToLine,
    LucideClapperboard,
    LucideHouse,
    LucideSettings,
    LucideTv,
} from '@lucide/angular';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { NgOptimizedImage } from '@angular/common';
import { QuicklinkDirective } from 'ngx-quicklink';

@Component({
    selector: 'streamhog-side-bar',
    imports: [
        LucideHouse,
        LucideClapperboard,
        RouterLink,
        QuicklinkDirective,
        RouterLinkActive,
        LucideTv,
        LucideSettings,
        LucideArrowLeftToLine,
        NgOptimizedImage,
        LucideArrowRightToLine,
    ],
    templateUrl: './side-bar.html',
    styleUrl: './side-bar.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SideBar {
    isOpen = input<boolean>(true);
    type = input<'SIDE' | 'OVERLAY'>();

    toggle = output();

    toggleIfOverlay() {
        if (this.type() === 'OVERLAY') {
            this.toggle.emit();
        }
    }
}
