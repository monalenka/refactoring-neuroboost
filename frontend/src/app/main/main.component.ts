import { Component, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../api.service';
import { CompareSliderComponent } from '../compare-slider/compare-slider.component';

@Component({
  selector: 'app-main',
  standalone: true,
  imports: [CommonModule, FormsModule, CompareSliderComponent],
  templateUrl: './main.component.html',
  styleUrls: ['./main.component.css']
})
export class MainComponent {
  selectedModel = 'baseline';

  selectedFile: File | null = null;
  selectedImageUrl: string | null = null;

  loading = false;
  resultImageUrl: string | null = null;
  errorMessage = '';

  history: any[] = [];

  isModelDropdownOpen = false;

  models = [
    {
      value: 'baseline',
      label: 'Universal',
      description: 'Для любых изображений'
    },
    {
      value: 'cats-finetuned',
      label: 'Cats Fine-tuned',
      description: 'Для изображений с котами'
    }
  ];

  constructor(
    private api: ApiService,
    private cdr: ChangeDetectorRef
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

    if (!input.files || input.files.length === 0) {
      return;
    }

    const file = input.files[0];

    this.selectedFile = file;
    this.errorMessage = '';
    this.resultImageUrl = null;

    if (this.selectedImageUrl) {
      URL.revokeObjectURL(this.selectedImageUrl);
    }

    this.selectedImageUrl = URL.createObjectURL(file);
    this.cdr.detectChanges();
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
      const blob = await this.api.enhance(this.selectedFile, this.selectedModel);
      const url = URL.createObjectURL(blob);

      this.resultImageUrl = url;

      this.history.unshift({
        id: Date.now().toString(),
        filename: this.selectedFile.name,
        model: this.selectedModelLabel,
        date: new Date(),
        resultUrl: url
      });
    } catch (err) {
      console.error(err);
      this.errorMessage = 'Ошибка при обработке изображения';
    } finally {
      this.loading = false;
      this.cdr.detectChanges();
    }
  }

  logout(): void {
    this.history = [];
    this.resultImageUrl = null;
    this.selectedFile = null;

    if (this.selectedImageUrl) {
      URL.revokeObjectURL(this.selectedImageUrl);
    }

    this.selectedImageUrl = null;
    this.cdr.detectChanges();

    alert('Выход (заглушка)');
  }
}