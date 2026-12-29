export interface TablePage<T> {
    items: T[];
    page: number;
    pageSize: number;
    totalItems: number;
}
