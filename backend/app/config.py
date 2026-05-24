import os
from pathlib import Path
# заготовка (предполагаемые доступные модели)

BASE_DIR = Path(__file__).parent.parent
TEMP_DIR = BASE_DIR / "temp_uploads"
MODELS_DIR = BASE_DIR / "models_data"
DB_PATH = BASE_DIR / "history.db"

MAX_FILE_SIZE_MB = 10
MAX_IMAGE_SIZE_PX = 2048

MODELS = {
    "baseline": {
        "path": MODELS_DIR / "RealESRGAN_x4plus.pth",
        "name": "Universal Real-ESRGAN",
        "description": "Оригинальная модель для любых изображений"
    },
    "cats-finetuned": {
        "path": MODELS_DIR / "realesrgan_cats.pth",
        "name": "Fine-tuned on Cats",
        "description": "Улучшенная модель для фото кошек"
    }
}