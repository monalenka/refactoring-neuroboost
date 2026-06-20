import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-compare-slider',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './compare-slider.component.html',
  styleUrls: ['./compare-slider.component.css']
})
export class CompareSliderComponent {
  @Input() beforeImageUrl: string | null = null;
  @Input() afterImageUrl: string | null = null;

  sliderValue = 50;
}