import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { Router, ActivatedRoute, RouterModule } from '@angular/router';
import { MonitorService } from '../../../core/services/monitor.service';

@Component({
  selector: 'app-api-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule],
  templateUrl: './api-form.component.html',
  styleUrl: './api-form.component.css'
})
export class ApiFormComponent implements OnInit {
  private fb = inject(FormBuilder);
  private monitorService = inject(MonitorService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  isEditMode = false;
  apiId: number | null = null;
  isLoading = false;

  apiForm = this.fb.group({
    name: ['', Validators.required],
    url: ['', [Validators.required, Validators.pattern('https?://.+')]],
    method: ['GET', Validators.required],
    expectedStatus: [200, [Validators.required, Validators.min(100), Validators.max(599)]],
    timeoutSeconds: [5, [Validators.required, Validators.min(1)]],
    intervalMinutes: [5, [Validators.required, Validators.min(1)]]
  });

  ngOnInit() {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.isEditMode = true;
      this.apiId = +id;
      this.loadApi(this.apiId);
    }
  }

  loadApi(id: number) {
    this.monitorService.getApiById(id).subscribe(api => {
      this.apiForm.patchValue({
        name: api.name,
        url: api.url,
        method: api.method,
        expectedStatus: api.expectedStatus,
        timeoutSeconds: api.timeoutSeconds,
        intervalMinutes: api.intervalMinutes
      });
    });
  }

  onSubmit() {
    if (this.apiForm.valid) {
      this.isLoading = true;
      const request: any = this.apiForm.value;

      const requestObs = this.isEditMode
        ? this.monitorService.updateApi(this.apiId!, request)
        : this.monitorService.createApi(request);

      requestObs.subscribe({
        next: () => {
          this.router.navigate(['/apis']);
        },
        error: () => {
          this.isLoading = false;
          alert('An error occurred while saving.');
        }
      });
    }
  }
}
