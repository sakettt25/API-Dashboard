import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiResponse, ApiStatusResponse, CreateApiRequest, UpdateApiRequest } from '../models/api.models';

@Injectable({
  providedIn: 'root'
})
export class MonitorService {
  private readonly API_URL = '/api/monitors';

  constructor(private http: HttpClient) {}

  getAllApis(): Observable<ApiResponse[]> {
    return this.http.get<ApiResponse[]>(this.API_URL);
  }

  getApiById(id: number): Observable<ApiResponse> {
    return this.http.get<ApiResponse>(`${this.API_URL}/${id}`);
  }

  getApiStatus(id: number): Observable<ApiStatusResponse> {
    return this.http.get<ApiStatusResponse>(`${this.API_URL}/${id}/status`);
  }

  createApi(request: CreateApiRequest): Observable<ApiResponse> {
    return this.http.post<ApiResponse>(this.API_URL, request);
  }

  updateApi(id: number, request: UpdateApiRequest): Observable<ApiResponse> {
    return this.http.put<ApiResponse>(`${this.API_URL}/${id}`, request);
  }

  toggleActive(id: number): Observable<ApiResponse> {
    return this.http.patch<ApiResponse>(`${this.API_URL}/${id}/toggle`, {});
  }

  deleteApi(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API_URL}/${id}`);
  }
}
