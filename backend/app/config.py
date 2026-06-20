import os
from pathlib import Path


BASE_DIR = Path(__file__).parent.parent
MODELS_DIR = BASE_DIR / "models_data"

MAX_IMAGE_SIZE_PX = 2048

MODELS = {
    "baseline": {
        "path": Path(os.getenv("BASELINE_MODEL_PATH", MODELS_DIR / "RealESRGAN_x4plus.onnx")),
        "name": "Universal Real-ESRGAN",
        "description": "Original Real-ESRGAN model for general images",
    },
    "cats-finetuned": {
        "path": Path(os.getenv("CATS_MODEL_PATH", MODELS_DIR / "realesrgan_cats_best.onnx")),
        "name": "Fine-tuned on Cats",
        "description": "Real-ESRGAN model fine-tuned for cat photos",
    },
}
