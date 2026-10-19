import { Component, computed, inject, input, OnInit, output, signal, viewChild } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AdminTasksService, ScheduledTaskResponse, ScheduledTaskUpdateRequest } from '../../../../api';
import { Modal } from '../../../shared/modal/modal';
import { ModalComponent } from '../../../shared/modal/modal.service';
import { Loading } from '../../../shared/loading/loading';
import { Select } from '../../../shared/select/select';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../error-message';

type Occurrence = ScheduledTaskUpdateRequest['occurrence'];
type DayOfWeek = NonNullable<ScheduledTaskUpdateRequest['dayOfWeek']>;
type IntervalUnit = 'MINUTES' | 'HOURS';

interface Option<T> {
    value: T;
    label: string;
}

const OCCURRENCE_OPTIONS: Option<Occurrence>[] = [
    { value: 'INTERVAL', label: 'Interval' },
    { value: 'DAILY', label: 'Daily' },
    { value: 'WEEKLY', label: 'Weekly' },
];

const UNIT_OPTIONS: Option<IntervalUnit>[] = [
    { value: 'MINUTES', label: 'Minutes' },
    { value: 'HOURS', label: 'Hours' },
];

const DAY_OPTIONS: Option<DayOfWeek>[] = (['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'] as const)
    .map(value => ({ value, label: value.charAt(0) + value.slice(1).toLowerCase() }));

const MINUTES_PER_UNIT: Record<IntervalUnit, number> = { MINUTES: 1, HOURS: 60 };
const MAX_INTERVAL_MINUTES = 7 * 24 * 60;
const DEFAULT_INTERVAL_MINUTES = 60;
const DEFAULT_TIME = '03:00';

@Component({
    selector: 'streamhog-task-dialog',
    imports: [Modal, Loading, Select],
    templateUrl: './task-dialog.html',
    styleUrl: './task-dialog.scss',
})
export class TaskDialog implements ModalComponent, OnInit {
    private adminTasksService = inject(AdminTasksService);
    private toastService = inject(ToastService);
    private readonly modal = viewChild.required(Modal);

    task = input.required<ScheduledTaskResponse>();

    saved = output<ScheduledTaskResponse>();
    closed = output<void>();

    readonly occurrenceOptions = OCCURRENCE_OPTIONS;
    readonly unitOptions = UNIT_OPTIONS;
    readonly dayOptions = DAY_OPTIONS;

    occurrence = signal(OCCURRENCE_OPTIONS[0]);
    intervalValue = signal(1);
    unit = signal(UNIT_OPTIONS[1]);
    time = signal(DEFAULT_TIME);
    day = signal(DAY_OPTIONS[6]);
    submitting = signal(false);

    intervalMinutes = computed(() => this.intervalValue() * MINUTES_PER_UNIT[this.unit().value]);
    maxIntervalValue = computed(() => MAX_INTERVAL_MINUTES / MINUTES_PER_UNIT[this.unit().value]);

    intervalError = computed(() => {
        const minutes = this.intervalMinutes();
        return Number.isInteger(this.intervalValue()) && minutes >= 1 && minutes <= MAX_INTERVAL_MINUTES
            ? undefined
            : 'Pick a whole number between 1 minute and 7 days';
    });

    valid = computed(() => this.occurrence().value === 'INTERVAL' ? !this.intervalError() : !!this.time());

    ngOnInit() {
        const task = this.task();
        this.occurrence.set(OCCURRENCE_OPTIONS.find(it => it.value === task.occurrence) ?? OCCURRENCE_OPTIONS[0]);

        const minutes = task.intervalMinutes ?? DEFAULT_INTERVAL_MINUTES;
        const unit = minutes % MINUTES_PER_UNIT.HOURS === 0 ? UNIT_OPTIONS[1] : UNIT_OPTIONS[0];
        this.unit.set(unit);
        this.intervalValue.set(minutes / MINUTES_PER_UNIT[unit.value]);

        this.time.set(task.timeOfDay?.slice(0, 5) ?? DEFAULT_TIME);
        this.day.set(DAY_OPTIONS.find(it => it.value === task.dayOfWeek) ?? DAY_OPTIONS[6]);
    }

    submit() {
        const occurrence = this.occurrence().value;
        const request: ScheduledTaskUpdateRequest = {
            enabled: this.task().enabled,
            occurrence,
            intervalMinutes: occurrence === 'INTERVAL' ? this.intervalMinutes() : undefined,
            timeOfDay: occurrence === 'INTERVAL' ? undefined : this.time(),
            dayOfWeek: occurrence === 'WEEKLY' ? this.day().value : undefined,
        };

        this.submitting.set(true);
        this.adminTasksService.updateTask(this.task().key, request).subscribe({
            next: saved => {
                this.saved.emit(saved);
                this.modal().close();
            },
            error: (error: HttpErrorResponse) => {
                this.submitting.set(false);
                this.toastService.error(errorMessage(error, `Failed saving ${this.task().name}`));
            },
        });
    }

    cancel() {
        this.modal().close();
    }
}
