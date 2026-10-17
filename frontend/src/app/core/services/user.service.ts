import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_ENDPOINTS } from '@/core/config/api-endpoints';
import { User, UserPayload } from '@/core/models/user.model';

/** Write operations on users. Reads are done with `httpResource` in the pages. */
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  create(payload: UserPayload): Observable<User> {
    return this.http.post<User>(API_ENDPOINTS.users.collection, payload);
  }

  update(userId: number, payload: UserPayload): Observable<User> {
    return this.http.put<User>(API_ENDPOINTS.users.byId(userId), payload);
  }

  delete(userId: number): Observable<void> {
    return this.http.delete<void>(API_ENDPOINTS.users.byId(userId));
  }
}
