/** Spring Data `Page<T>` JSON shape. `number` is the zero-based page index. */
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface PageQuery {
  /** Zero-based page index. */
  page: number;
  size: number;
}
