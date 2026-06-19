import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MonitorService } from '../../../core/services/monitor.service';
import { ApiResponse } from '../../../core/models/api.models';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-api-list',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './api-list.component.html',
  styleUrl: './api-list.component.css'
})
export class ApiListComponent implements OnInit {
  private monitorService = inject(MonitorService);
  apis: ApiResponse[] = [];
  isLoading = true;

  ngOnInit() {
    this.loadApis();
  }

  loadApis() {
    this.isLoading = true;
    this.monitorService.getAllApis().subscribe({
      next: (data) => {
        this.apis = data;
        this.isLoading = false;
      },
      error: () => this.isLoading = false
    });
  }

  toggleActive(api: ApiResponse) {
    api.active = !api.active;
    this.monitorService.toggleActive(api.id).subscribe({
      error: () => {
        api.active = !api.active;
      }
    });
  }

  deleteApi(id: number) {
    if (confirm('Are you sure you want to delete this monitor?')) {
      this.monitorService.deleteApi(id).subscribe(() => {
        this.apis = this.apis.filter(a => a.id !== id);
      });
    }
  }
}
