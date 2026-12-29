import { Component, computed, input, output, signal } from '@angular/core';
import { LucideChevronDown, LucideMonitor, LucideSmartphone, LucideTrash, LucideTv } from '@lucide/angular';
import { formatDistanceToNowStrict, parseISO } from 'date-fns';
import { SessionResponse } from '../../../../api';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';

@Component({
    selector: 'streamhog-idle-sessions',
    imports: [DateFormatPipe, LucideChevronDown, LucideMonitor, LucideSmartphone, LucideTrash, LucideTv],
    templateUrl: './idle-sessions.html',
    styleUrl: './idle-sessions.scss',
})
export class IdleSessions {
    sessions = input.required<SessionResponse[]>();
    remove = output<SessionResponse>();

    expanded = signal(false);
    shown = computed(() => this.sessions().map(session => {
        const lastUsed = session.lastUsed ?? session.dateCreated;
        return {
            ...session,
            kind: this.kind(session.deviceName),
            lastUsed,
            lastUsedAgo: formatDistanceToNowStrict(parseISO(lastUsed), { addSuffix: true }),
        };
    }));

    private kind(deviceName: string) {
        if (/\btv\b/i.test(deviceName)) {
            return 'tv';
        }
        return /android|iphone|ios/i.test(deviceName) ? 'phone' : 'computer';
    }
}
