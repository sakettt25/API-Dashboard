import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { HistoryResponse } from '../models/api.models';

@Injectable({
  providedIn: 'root'
})
export class HistoryService {
  private readonly API_URL = '/api/history';

  constructor(private http: HttpClient) {}

  getHistory(apiId: number): Observable<HistoryResponse[]> {
    return this.http.get<HistoryResponse[]>(`${this.API_URL}/${apiId}`);
  }

  getRecentHistory(apiId: number, limit: number = 20): Observable<HistoryResponse[]> {
    return this.http.get<HistoryResponse[]>(`${this.API_URL}/${apiId}/recent?limit=${limit}`);
  }
}
