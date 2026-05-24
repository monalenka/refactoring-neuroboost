import io
from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.responses import Response
from PIL import Image
import numpy as np
from realesrgan import RealESRGANer
from basicsr.archs.rrdbnet_arch import RRDBNet
import torch

app = FastAPI(title="AI Super-Resolution Minimal")

device = "cuda" if torch.cuda.is_available() else "cpu"
print(f"Using device: {device}")

# загрузка модели при старте
model_path = "models_data/RealESRGAN_x4plus.pth"
model = RRDBNet(num_in_ch=3, num_out_ch=3, num_feat=64, num_block=23, num_grow_ch=32, scale=4)
upsampler = RealESRGANer(
    scale=4,
    model_path=model_path,
    model=model,
    tile=0,          # пока без тайлинга
    tile_pad=10,
    pre_pad=0,
    device=device
)

@app.post("/enhance")
async def enhance(file: UploadFile = File(...)):
    if file.content_type not in ["image/jpeg", "image/png", "image/webp"]:
        raise HTTPException(400, "Unsupported file format. Use JPEG, PNG or WebP.")

    contents = await file.read()
    try:
        img = Image.open(io.BytesIO(contents)).convert("RGB")
        MAX_SIZE = 800
        if img.width > MAX_SIZE or img.height > MAX_SIZE:
            img.thumbnail((MAX_SIZE, MAX_SIZE), Image.Resampling.LANCZOS)
    except Exception:
        raise HTTPException(400, "Invalid image file")

    # конверование PIL в numpy
    img_np = np.array(img)

    # инференс
    try:
        output_np, _ = upsampler.enhance(img_np, outscale=4)
    except Exception as e:
        raise HTTPException(500, f"Enhancement failed: {str(e)}")

    # конвертируем обратно
    output_img = Image.fromarray(output_np)
    buf = io.BytesIO()
    output_img.save(buf, format="PNG")
    buf.seek(0)

    return Response(content=buf.getvalue(), media_type="image/png")