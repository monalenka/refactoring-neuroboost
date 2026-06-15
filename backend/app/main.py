import io
from functools import lru_cache

import numpy as np
from fastapi import FastAPI, File, HTTPException, Query, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import Response
from PIL import Image

from config import MAX_IMAGE_SIZE_PX, MODELS


app = FastAPI(title="Neuroboost PTH Test Backend", version="0.1.0")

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


def _resize_for_test(img: Image.Image, max_size: int) -> Image.Image:
    if img.width <= max_size and img.height <= max_size:
        return img

    resized = img.copy()
    resized.thumbnail((max_size, max_size), Image.Resampling.LANCZOS)
    return resized


@lru_cache(maxsize=len(MODELS))
def _get_upsampler(model_id: str):
    if model_id not in MODELS:
        raise HTTPException(404, f"Unknown model_id: {model_id}")

    model_path = MODELS[model_id]["path"]
    if not model_path.exists():
        raise HTTPException(503, f"Model weights not found: {model_path}")

    try:
        import torch
        from basicsr.archs.rrdbnet_arch import RRDBNet
        from realesrgan import RealESRGANer
    except Exception as exc:
        raise HTTPException(503, f"ML dependencies are not available: {exc}") from exc

    device = "cuda" if torch.cuda.is_available() else "cpu"
    network = RRDBNet(
        num_in_ch=3,
        num_out_ch=3,
        num_feat=64,
        num_block=23,
        num_grow_ch=32,
        scale=4,
    )

    return RealESRGANer(
        scale=4,
        model_path=str(model_path),
        model=network,
        tile=0,
        tile_pad=10,
        pre_pad=0,
        device=device,
    )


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

    upsampler = _get_upsampler(model_id)
    contents = await file.read()
    if not contents:
        raise HTTPException(400, "Empty file")

    img = _resize_for_test(_load_image(contents), max_size)
    img_np = np.array(img)

    try:
        output_np, _ = upsampler.enhance(img_np, outscale=outscale)
    except Exception as exc:
        raise HTTPException(500, f"Enhancement failed: {exc}") from exc

    output_img = Image.fromarray(output_np)
    buf = io.BytesIO()
    output_img.save(buf, format="PNG")
    buf.seek(0)

    return Response(
        content=buf.getvalue(),
        media_type="image/png",
        headers={"X-Model-Id": model_id},
    )
