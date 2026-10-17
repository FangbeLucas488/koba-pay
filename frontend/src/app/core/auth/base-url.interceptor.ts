import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';

import { environment } from '@/environments/environment';

/** Prefixes every root-relative request ("/users") with the backend URL from `.env`. */
export const baseUrlInterceptor: HttpInterceptorFn = (request, next) => {
  const apiBaseUrl = `${environment.apiUrl}`;
  const isRelativeApiCall = request.url.startsWith('/');
  return next(isRelativeApiCall ? request.clone({ url: `${apiBaseUrl}${request.url}` }) : request);
};
