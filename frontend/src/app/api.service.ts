import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private base = 'http://localhost:8000';

  constructor(private http: HttpClient) {}

  upload(file: File, modelId: string): Observable<{ taskId: string; statusUrl: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ taskId: string; statusUrl: string }>(
      `${this.base}/upload?model_id=${modelId}`,
      formData
    );
  }

  getStatus(taskId: string): Observable<any> {
    return this.http.get(`${this.base}/status/${taskId}`);
  }

  download(taskId: string): Observable<Blob> {
    return this.http.get(`${this.base}/download/${taskId}`, { responseType: 'blob' });
  }

  getHistory(): Observable<any[]> {
    return this.http.get<any[]>(`${this.base}/history`);
  }
}