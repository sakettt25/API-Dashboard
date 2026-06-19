import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MonitorService } from '../../../core/services/monitor.service';
import { HistoryService } from '../../../core/services/history.service';
import { ApiResponse, ApiStatusResponse, HistoryResponse } from '../../../core/models/api.models';
import { forkJoin } from 'rxjs';

@Component({
  selector: 'app-api-detail',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './api-detail.component.html',
  styleUrl: './api-detail.component.css'
})
export class ApiDetailComponent implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private monitorService = inject(MonitorService);
  private historyService = inject(HistoryService);

  api: ApiResponse | null = null;
  apiStatus: ApiStatusResponse | null = null;
  history: HistoryResponse[] = [];
  isLoading = true;
  errorMessage: string | null = null;
  private intervalId: any;

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loadData(+id);
      
      // Auto refresh data every 30 seconds
      this.intervalId = setInterval(() => {
        this.loadData(+id);
      }, 30000);
    } else {
      this.errorMessage = 'No API ID provided.';
      this.isLoading = false;
    }
  }

  ngOnDestroy() {
    if (this.intervalId) {
      clearInterval(this.intervalId);
    }
  }

  loadData(id: number) {
    forkJoin({
      api: this.monitorService.getApiById(id),
      status: this.monitorService.getApiStatus(id),
      history: this.historyService.getRecentHistory(id, 10)
    }).subscribe({
      next: (data) => {
        this.api = data.api;
        this.apiStatus = data.status;
        this.history = data.history;
        this.isLoading = false;
        this.errorMessage = null;
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err.status === 404 ? 'Monitor not found.' : 'Failed to load monitor details.';
      }
    });
  }
}
