import { Component, inject, OnInit, signal } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { LucideCheck } from '@lucide/angular';
import { SetupProvider } from '../service/setup-provider';
import { AdminStep } from './steps/admin-step/admin-step';
import { MetadataStep } from './steps/metadata-step/metadata-step';
import { LibrariesStep } from './steps/libraries-step/libraries-step';

type Step = 'admin' | 'metadata' | 'libraries';

const STEPS: { id: Step, label: string }[] = [
    { id: 'admin', label: 'Admin account' },
    { id: 'metadata', label: 'Metadata' },
    { id: 'libraries', label: 'Libraries' },
];

@Component({
    selector: 'streamhog-setup',
    imports: [NgOptimizedImage, LucideCheck, AdminStep, MetadataStep, LibrariesStep],
    templateUrl: './setup.html',
    styleUrl: './setup.scss',
})
export class Setup implements OnInit {
    private setupProvider = inject(SetupProvider);

    readonly steps = STEPS;
    step = signal<Step | undefined>(undefined);

    ngOnInit() {
        this.setupProvider.getStatus().subscribe(status => {
            this.step.set(status === 'ADMIN_REQUIRED' ? 'admin' : 'metadata');
        });
    }

    stepIndex(step: Step | undefined): number {
        return STEPS.findIndex(it => it.id === step);
    }
}
