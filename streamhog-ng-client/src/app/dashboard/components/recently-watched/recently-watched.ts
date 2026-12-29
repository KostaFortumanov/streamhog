import { booleanAttribute, Component, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RecentWatchPageResponse } from '../../../../api';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { Table } from '../../../shared/table/table';
import { TableColumn } from '../../../shared/table/table-column';

@Component({
    selector: 'streamhog-recently-watched',
    imports: [RouterLink, DateFormatPipe, Table, TableColumn],
    templateUrl: './recently-watched.html',
    styleUrl: './recently-watched.scss',
})
export class RecentlyWatched {
    page = input.required<RecentWatchPageResponse>();
    loading = input(false, { transform: booleanAttribute });
    pageChange = output<number>();
}
