import io
from functools import lru_cache

import numpy as np
import onnxruntime as ort
from fastapi import FastAPI, File, HTTPException, Query, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import Response
from PIL import Image

from config import MAX_IMAGE_SIZE_PX, MODELS


app = FastAPI(title="Neuroboost ONNX Backend", version="0.2.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)


def _model_status(model_id: str, model_cfg: dict) -> dict:
    path = model_cfg["path"]
    return {
        "id": model_id,
        "name": model_cfg["name"],
        "description": model_cfg["description"],
        "path": str(path),
        "available": path.exists(),
    }


def _load_image(contents: bytes) -> Image.Image:
    try:
        return Image.open(io.BytesIO(contents)).convert("RGB")
    except Exception as exc:
        raise HTTPException(400, "Invalid image file") from exc


def _resize_to_limit(img: Image.Image, max_size: int) -> Image.Image:
    if img.width <= max_size and img.height <= max_size:
        return img

    resized = img.copy()
    resized.thumbnail((max_size, max_size), Image.Resampling.LANCZOS)
    return resized


@lru_cache(maxsize=len(MODELS))
def _get_session(model_id: str):
    if model_id not in MODELS:
        raise HTTPException(404, f"Unknown model_id: {model_id}")

    model_path = MODELS[model_id]["path"]
    if not model_path.exists():
        raise HTTPException(503, f"ONNX model not found: {model_path}")

    try:
        session = ort.InferenceSession(str(model_path), providers=["CPUExecutionProvider"])
    except Exception as exc:
        raise HTTPException(503, f"Cannot load ONNX model: {exc}") from exc

    return session


def _preprocess(img: Image.Image) -> np.ndarray:
    data = np.asarray(img, dtype=np.float32) / 255.0
    return np.transpose(data, (2, 0, 1))[None, ...]


def _postprocess(output: np.ndarray) -> Image.Image:
    if output.ndim != 4 or output.shape[0] != 1 or output.shape[1] != 3:
        raise HTTPException(500, f"Unexpected ONNX output shape: {list(output.shape)}")

    data = output[0]
    data = np.transpose(data, (1, 2, 0))
    data = np.clip(data, 0.0, 1.0)
    data = (data * 255.0).round().astype(np.uint8)
    return Image.fromarray(data, mode="RGB")


@app.get("/health")
async def health():
    return {
        "status": "ok",
        "models": [_model_status(model_id, cfg) for model_id, cfg in MODELS.items()],
    }


@app.get("/models")
async def list_models():
    return {"models": [_model_status(model_id, cfg) for model_id, cfg in MODELS.items()]}


@app.post("/enhance")
async def enhance(
    file: UploadFile = File(...),
    model_id: str = Query("cats-finetuned"),
    outscale: float = Query(4.0, ge=1.0, le=4.0),
    max_size: int = Query(800, ge=64, le=MAX_IMAGE_SIZE_PX),
):
    if file.content_type not in {"image/jpeg", "image/png", "image/webp"}:
        raise HTTPException(400, "Unsupported file format. Use JPEG, PNG or WebP.")
    if outscale != 4.0:
        raise HTTPException(400, "ONNX Real-ESRGAN export supports only fixed outscale=4.")

    session = _get_session(model_id)
    contents = await file.read()
    if not contents:
        raise HTTPException(400, "Empty file")

    img = _resize_to_limit(_load_image(contents), max_size)
    input_tensor = _preprocess(img)

    try:
        input_name = session.get_inputs()[0].name
        output_name = session.get_outputs()[0].name
        output_np = session.run([output_name], {input_name: input_tensor})[0]
    except Exception as exc:
        raise HTTPException(500, f"Enhancement failed: {exc}") from exc

    output_img = _postprocess(output_np)
    buf = io.BytesIO()
    output_img.save(buf, format="PNG")
    buf.seek(0)

    return Response(
        content=buf.getvalue(),
        media_type="image/png",
        headers={"X-Model-Id": model_id},
    )
