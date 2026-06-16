import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ApiService {
    private base = 'http://localhost:8000';

    async enhance(file: File, modelId: string): Promise<Blob> {
        const formData = new FormData();
        formData.append('file', file);
        const url = `${this.base}/enhance?model_id=${modelId}&outscale=4&max_size=400`;
        console.log('Sending request to:', url);
        const response = await fetch(url, { method: 'POST', body: formData });
        console.log('Response status:', response.status);
        if (!response.ok) {
            throw new Error(`HTTP error ${response.status}`);
        }
        const blob = await response.blob();
        console.log('Blob received, size:', blob.size);
        return blob;
    }
}