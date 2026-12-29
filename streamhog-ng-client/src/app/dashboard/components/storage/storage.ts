import { Component, computed, input } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { LucideHardDrive, LucideTriangleAlert } from '@lucide/angular';
import { StorageResponse } from '../../../../api';
import { FileSizePipe } from '../../file-size-pipe';

const LOW_SPACE_PERCENT = 90;

@Component({
    selector: 'streamhog-storage',
    imports: [DecimalPipe, FileSizePipe, LucideHardDrive, LucideTriangleAlert],
    templateUrl: './storage.html',
    styleUrl: './storage.scss',
})
export class Storage {
    storage = input.required<StorageResponse>();

    volumes = computed(() => this.storage().volumes.map(volume => {
        const usedBytes = volume.totalBytes - volume.freeBytes;
        const percent = volume.totalBytes > 0 ? usedBytes / volume.totalBytes * 100 : 0;
        return { ...volume, usedBytes, percent, low: percent >= LOW_SPACE_PERCENT };
    }));
}
