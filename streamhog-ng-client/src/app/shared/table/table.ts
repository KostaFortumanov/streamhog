import { NgTemplateOutlet } from '@angular/common';
import { booleanAttribute, Component, computed, contentChildren, input, output } from '@angular/core';
import { TablePage } from './models/table-page';
import { TableColumn } from './table-column';

@Component({
    selector: 'streamhog-table',
    imports: [NgTemplateOutlet],
    templateUrl: './table.html',
    styleUrl: './table.scss',
})
export class Table<T extends { id: number | string }> {
    page = input.required<TablePage<T>>();
    label = input.required<string>();
    emptyText = input.required<string>();
    loading = input(false, { transform: booleanAttribute });
    pageChange = output<number>();

    columns = contentChildren<TableColumn<T>>(TableColumn);

    range = computed(() => {
        const { items, page, pageSize, totalItems } = this.page();
        const start = page * pageSize;
        return items.length ? `${start + 1}–${start + items.length} of ${totalItems}` : `0 of ${totalItems}`;
    });
    hasNext = computed(() => {
        const { page, pageSize, totalItems } = this.page();
        return (page + 1) * pageSize < totalItems;
    });
}
