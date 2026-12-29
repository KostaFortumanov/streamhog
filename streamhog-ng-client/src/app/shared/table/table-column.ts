import { booleanAttribute, Directive, inject, input, TemplateRef } from '@angular/core';
import { TableCellContext } from './models/table-cell-context';

@Directive({ selector: 'ng-template[streamhogTableColumn]' })
export class TableColumn<T> {
    readonly template = inject<TemplateRef<TableCellContext<T>>>(TemplateRef);

    header = input.required<string>({ alias: 'streamhogTableColumn' });
    rows = input.required<T[]>();
    secondary = input(false, { transform: booleanAttribute });

    static ngTemplateContextGuard<T>(_: TableColumn<T>, context: unknown): context is TableCellContext<T> {
        return true;
    }
}
