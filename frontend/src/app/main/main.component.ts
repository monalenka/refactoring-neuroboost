import { Component, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../api.service';

@Component({
    selector: 'app-main',
    standalone: true,
    imports: [CommonModule, FormsModule],
    templateUrl: './main.component.html',
    styleUrls: ['./main.component.css']
})
export class MainComponent {
    selectedModel = 'baseline';
    selectedFile: File | null = null;
    loading = false;
    resultImageUrl: string | null = null;
    errorMessage = '';
    history: any[] = [];

    constructor(private api: ApiService, private cdr: ChangeDetectorRef) { }

    onFileSelected(event: Event) {
        const input = event.target as HTMLInputElement;
        if (input.files && input.files.length) {
            this.selectedFile = input.files[0];
            this.errorMessage = '';
            this.cdr.detectChanges();
        }
    }

    async onUpload() {
        if (!this.selectedFile) {
            this.errorMessage = 'Выберите файл';
            this.cdr.detectChanges();
            return;
        }
        this.loading = true;
        this.resultImageUrl = null;
        this.errorMessage = '';
        this.cdr.detectChanges();

        try {
            const blob = await this.api.enhance(this.selectedFile, this.selectedModel);
            const url = URL.createObjectURL(blob);
            this.resultImageUrl = url;
            const newEntry = {
                id: Date.now().toString(),
                filename: this.selectedFile!.name,
                model: this.selectedModel,
                date: new Date(),
                resultUrl: url
            };
            this.history.unshift(newEntry);
        } catch (err) {
            console.error(err);
            this.errorMessage = 'Ошибка при обработке.';
        } finally {
            this.loading = false;
            this.cdr.detectChanges();
        }
    }

    logout() {
        this.history = [];
        this.resultImageUrl = null;
        this.cdr.detectChanges();
        alert('Выход (заглушка)');
    }
}