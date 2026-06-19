import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './landing.component.html',
  styleUrls: ['./landing.component.css']
})
export class LandingComponent {
  activeExampleIndex = 0;

  examples = [
    {
      title: 'Портрет кошки',
      description:
        'Повышение детализации шерсти и восстановление мелких деталей.',
      before: '/mock/examples/cat1-before.jpg',
      after: '/mock/examples/cat1-after.png'
    },
    {
      title: 'Крупный план',
      description:
        'Улучшение резкости и качества изображения без потери естественности.',
      before: '/mock/examples/cat2-before.jpg',
      after: '/mock/examples/cat2-after.png'
    }
  ];

  get activeExample() {
    return this.examples[this.activeExampleIndex];
  }

  selectExample(index: number): void {
    this.activeExampleIndex = index;
  }

  previousExample(): void {
    this.activeExampleIndex =
      this.activeExampleIndex === 0
        ? this.examples.length - 1
        : this.activeExampleIndex - 1;
  }

  nextExample(): void {
    this.activeExampleIndex =
      this.activeExampleIndex === this.examples.length - 1
        ? 0
        : this.activeExampleIndex + 1;
  }
}