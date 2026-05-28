import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  AuthRequestDto,
  AuthResponseDto,
  CurrentUserResponseDto,
  RegisterRequestDto
} from '../../models/dto';
import { API_BASE_URL } from '../../core/config/api-base-url.token';

@Injectable({ providedIn: 'root' })
export class AuthApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(API_BASE_URL);
  private readonly endpoint = `${this.baseUrl}/api/auth`;

  register(request: RegisterRequestDto): Observable<AuthResponseDto> {
    return this.http.post<AuthResponseDto>(`${this.endpoint}/register`, request, { withCredentials: true });
  }

  login(request: AuthRequestDto): Observable<AuthResponseDto> {
    return this.http.post<AuthResponseDto>(`${this.endpoint}/login`, request, { withCredentials: true });
  }

  refresh(): Observable<AuthResponseDto> {
    return this.http.post<AuthResponseDto>(`${this.endpoint}/refresh`, {}, { withCredentials: true });
  }

  logout(): Observable<void> {
    return this.http.post<void>(`${this.endpoint}/logout`, {}, { withCredentials: true });
  }

  me(): Observable<CurrentUserResponseDto> {
    return this.http.get<CurrentUserResponseDto>(`${this.endpoint}/me`);
  }
}