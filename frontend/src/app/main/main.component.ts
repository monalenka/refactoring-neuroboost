import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { CompareSliderComponent } from '../compare-slider/compare-slider.component';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-main',
  standalone: true,
  imports: [CommonModule, FormsModule, CompareSliderComponent],
  templateUrl: './main.component.html',
  styleUrls: ['./main.component.css']
})
export class MainComponent implements OnInit {
  selectedModel = 'baseline';
  selectedFile: File | null = null;
  selectedImageUrl: string | null = null;
  loading = false;
  resultImageUrl: string | null = null;
  errorMessage = '';
  history: any[] = [];
  isModelDropdownOpen = false;
  private currentTaskId: string | null = null;

  models = [
    { value: 'baseline', label: 'Universal', description: 'Для любых изображений' },
    { value: 'cats-finetuned', label: 'Cats Fine-tuned', description: 'Для изображений с котами' }
  ];

  constructor(
    private api: ApiService,
    private cdr: ChangeDetectorRef,
    private authService: AuthService,
    private router: Router
  ) {}

  get selectedModelLabel(): string {
    return this.models.find(m => m.value === this.selectedModel)?.label || 'Universal';
  }

  get selectedModelDescription(): string {
    return this.models.find(m => m.value === this.selectedModel)?.description || '';
  }

  toggleModelDropdown(): void {
    this.isModelDropdownOpen = !this.isModelDropdownOpen;
  }

  selectModel(value: string): void {
    this.selectedModel = value;
    this.isModelDropdownOpen = false;
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;
    const file = input.files[0];
    this.selectedFile = file;
    this.errorMessage = '';
    this.resultImageUrl = null;
    if (this.selectedImageUrl) URL.revokeObjectURL(this.selectedImageUrl);
    this.selectedImageUrl = URL.createObjectURL(file);
    this.cdr.detectChanges();
  }

  async ngOnInit(): Promise<void> {
    await this.loadHistory();
    this.cdr.detectChanges();
  }

  private async resizeImage(file: File, maxSize: number = 800): Promise<File> {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = (e) => {
        const img = new Image();
        img.onload = () => {
          let width = img.width;
          let height = img.height;
          if (width <= maxSize && height <= maxSize) {
            resolve(file);
            return;
          }
          const scale = Math.min(maxSize / width, maxSize / height);
          const newWidth = Math.round(width * scale);
          const newHeight = Math.round(height * scale);
          const canvas = document.createElement('canvas');
          canvas.width = newWidth;
          canvas.height = newHeight;
          const ctx = canvas.getContext('2d')!;
          ctx.drawImage(img, 0, 0, newWidth, newHeight);
          canvas.toBlob((blob) => {
            if (!blob) {
              reject(new Error('Failed to resize'));
              return;
            }
            resolve(new File([blob], file.name, { type: file.type }));
          }, file.type);
        };
        img.onerror = reject;
        img.src = e.target?.result as string;
      };
      reader.onerror = reject;
      reader.readAsDataURL(file);
    });
  }

  async onUpload(): Promise<void> {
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
      const resizedFile = await this.resizeImage(this.selectedFile, 800);
      const response = await firstValueFrom(this.api.upload(resizedFile, this.selectedModel));
      const taskId = response.taskId;
      this.currentTaskId = taskId;
      console.log('Task ID:', taskId);

      let statusData = null;
      let attempts = 0;
      const maxAttempts = 60;
      const delay = 2000;

      while (attempts < maxAttempts) {
        attempts++;
        statusData = await firstValueFrom(this.api.getStatus(taskId));
        console.log(`Attempt ${attempts}: status =`, statusData.status);

        if (statusData.status === 'DONE') break;
        if (statusData.status === 'FAILED') {
          throw new Error(statusData.error || 'Processing failed');
        }
        await this.sleep(delay);
      }

      if (!statusData || statusData.status !== 'DONE') {
        throw new Error('Timeout waiting for processing');
      }

      const blob = await firstValueFrom(this.api.download(taskId));
      const url = URL.createObjectURL(blob);
      this.resultImageUrl = url;

      // Добавляем запись в историю с реальным taskId и локальным url
      this.history.unshift({
        id: taskId,
        filename: this.selectedFile!.name,
        model: this.selectedModelLabel,
        date: new Date(),
        resultUrl: url  // для текущего сеанса
      });

    } catch (err: any) {
      console.error(err);
      this.errorMessage = err.message || 'Ошибка при обработке изображения';
    } finally {
      this.loading = false;
      this.cdr.detectChanges();
    }
  }

  async loadHistory(): Promise<void> {
    try {
      const historyData = await firstValueFrom(this.api.getHistory());
      this.history = historyData.map((item: any) => ({
        id: item.taskId || item.id,
        filename: item.inputPath?.split('/').pop() || 'image',
        model: item.modelId,
        date: new Date(item.createdAt),
        resultUrl: null  // без локального blob, скачивание через метод
      }));
    } catch (err) {
      console.error('Failed to load history:', err);
    }
  }

  // Новый метод для скачивания из истории
  async downloadHistoryItem(taskId: string): Promise<void> {
    try {
      const blob = await firstValueFrom(this.api.download(taskId));
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `enhanced_${taskId}.png`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    } catch (err) {
      console.error('Download failed:', err);
      this.errorMessage = 'Не удалось скачать изображение';
      this.cdr.detectChanges();
    }
  }

  private sleep(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  logout(): void {
    this.authService.logout();
    this.history = [];
    this.resultImageUrl = null;
    this.selectedFile = null;
    if (this.selectedImageUrl) URL.revokeObjectURL(this.selectedImageUrl);
    this.selectedImageUrl = null;
    this.currentTaskId = null;
    this.cdr.detectChanges();
    this.router.navigate(['/login']);
  }
}