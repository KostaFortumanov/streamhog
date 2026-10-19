import { Component, effect, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { LucidePencil, LucidePlay } from '@lucide/angular';
import { format, parse } from 'date-fns';
import { AdminTasksService, ScheduledTaskResponse } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { ModalService } from '../../../shared/modal/modal.service';
import { ToastService } from '../../../layout/toasts/toast.service';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { TaskDialog } from '../../dialogs/task-dialog/task-dialog';
import { errorMessage } from '../../error-message';

const POLL_INTERVAL_MS = 2000;
const MINUTES_PER_HOUR = 60;

@Component({
    selector: 'streamhog-tasks-settings',
    imports: [Loading, DateFormatPipe, LucidePlay, LucidePencil],
    templateUrl: './tasks.html',
    styleUrl: './tasks.scss',
})
export class TasksSettings {
    private adminTasksService = inject(AdminTasksService);
    private modalService = inject(ModalService);
    private toastService = inject(ToastService);

    tasks = rxResource({ stream: () => this.adminTasksService.findTasks() });

    constructor() {
        effect(onCleanup => {
            const tasks = this.tasks.value();
            if (!tasks) {
                return;
            }
            const nextRuns = tasks.filter(task => task.nextRun).map(task => Date.parse(task.nextRun!) - Date.now());
            const delay = tasks.some(task => task.running)
                ? POLL_INTERVAL_MS
                : Math.min(...nextRuns) + POLL_INTERVAL_MS;
            if (Number.isFinite(delay)) {
                const timeout = setTimeout(() => this.tasks.reload(), Math.max(delay, POLL_INTERVAL_MS));
                onCleanup(() => clearTimeout(timeout));
            }
        });
    }

    schedule(task: ScheduledTaskResponse) {
        switch (task.occurrence) {
            case 'INTERVAL':
                return `Every ${this.interval(task.intervalMinutes ?? 0)}`;
            case 'DAILY':
                return `Daily at ${this.time(task)}`;
            case 'WEEKLY':
                return `Every ${this.day(task)} at ${this.time(task)}`;
        }
    }

    percent(task: ScheduledTaskResponse) {
        return task.progressTotal ? (task.progressCurrent ?? 0) / task.progressTotal * 100 : 0;
    }

    duration(task: ScheduledTaskResponse) {
        if (!task.lastStarted || !task.lastFinished) {
            return '';
        }
        const seconds = Math.round((Date.parse(task.lastFinished) - Date.parse(task.lastStarted)) / 1000);
        const hours = Math.floor(seconds / 3600);
        const minutes = Math.floor(seconds % 3600 / 60);
        if (hours > 0) {
            return `${hours}h ${minutes}m`;
        } else if (minutes > 0) {
            return `${minutes}m ${seconds % 60}s`;
        } else {
            return `${seconds}s`;
        }
    }

    edit(task: ScheduledTaskResponse) {
        const ref = this.modalService.open(TaskDialog, { task });
        ref.instance.saved.subscribe(saved => {
            this.toastService.success(`Saved ${saved.name}`);
            this.replace(saved);
        });
    }

    setEnabled(task: ScheduledTaskResponse, enabled: boolean) {
        this.adminTasksService.updateTask(task.key, {
            enabled,
            occurrence: task.occurrence,
            intervalMinutes: task.intervalMinutes,
            timeOfDay: task.timeOfDay,
            dayOfWeek: task.dayOfWeek,
        }).subscribe({
            next: saved => this.replace(saved),
            error: (error: HttpErrorResponse) => {
                this.toastService.error(errorMessage(error, `Failed saving ${task.name}`));
                this.tasks.reload();
            },
        });
    }

    run(task: ScheduledTaskResponse) {
        this.adminTasksService.runTask(task.key).subscribe({
            next: () => {
                this.toastService.success(`Started ${task.name}`);
                this.tasks.reload();
            },
            error: (error: HttpErrorResponse) => {
                this.toastService.error(errorMessage(error, `Failed starting ${task.name}`));
                this.tasks.reload();
            },
        });
    }

    private replace(saved: ScheduledTaskResponse) {
        this.tasks.update(tasks => tasks?.map(task => task.key === saved.key ? saved : task));
    }

    private interval(minutes: number) {
        if (minutes % MINUTES_PER_HOUR === 0) {
            const hours = minutes / MINUTES_PER_HOUR;
            return hours === 1 ? 'hour' : `${hours} hours`;
        }
        return minutes === 1 ? 'minute' : `${minutes} minutes`;
    }

    private time(task: ScheduledTaskResponse) {
        return task.timeOfDay ? format(parse(task.timeOfDay.slice(0, 5), 'HH:mm', new Date()), 'p') : '';
    }

    private day(task: ScheduledTaskResponse) {
        const day = task.dayOfWeek ?? '';
        return day.charAt(0) + day.slice(1).toLowerCase();
    }
}
