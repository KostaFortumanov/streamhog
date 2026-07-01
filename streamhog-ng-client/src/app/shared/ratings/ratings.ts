import { Component, input } from '@angular/core';
import { LucideCircle, LucideSquare, LucideStar, LucideUsers } from '@lucide/angular';
import { RatingResponse } from '../../../api';

@Component({
    selector: 'streamhog-ratings',
    imports: [
        LucideCircle,
        LucideSquare,
        LucideStar,
        LucideUsers,
    ],
    templateUrl: './ratings.html',
    styleUrl: './ratings.scss',
})
export class Ratings {
    ratings = input<RatingResponse[]>([]);
}
