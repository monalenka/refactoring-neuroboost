import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ApiService {
    private base = 'http://localhost:8000';

    async upload(file: File, modelId: string): Promise<string> {
        const formData = new FormData();
        formData.append('file', file);
        const url = `${this.base}/upload?model_id=${modelId}`;
        console.log('Uploading to:', url);
        const response = await fetch(url, { method: 'POST', body: formData });
        if (!response.ok) {
            const text = await response.text();
            console.error('Error response:', text);
            throw new Error(`Upload failed: ${response.status} - ${text}`);
        }
        const data = await response.json();
        return data.taskId;
    }

    async getStatus(taskId: string): Promise<any> {
        const url = `${this.base}/status/${taskId}`;
        const response = await fetch(url);
        if (!response.ok) {
            throw new Error(`Status request failed: ${response.status}`);
        }
        return await response.json();
    }

    async download(taskId: string): Promise<Blob> {
        const url = `${this.base}/download/${taskId}`;
        const response = await fetch(url);
        if (!response.ok) {
            throw new Error(`Download failed: ${response.status}`);
        }
        return await response.blob();
    }
}