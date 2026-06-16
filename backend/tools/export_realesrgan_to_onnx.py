import argparse
import json
import time
from pathlib import Path

import numpy as np
import onnx
import onnxruntime as ort
import torch
from basicsr.archs.rrdbnet_arch import RRDBNet
from PIL import Image


def build_model() -> RRDBNet:
    return RRDBNet(
        num_in_ch=3,
        num_out_ch=3,
        num_feat=64,
        num_block=23,
        num_grow_ch=32,
        scale=4,
    )


def load_state_dict(pth_path: Path) -> dict:
    checkpoint = torch.load(pth_path, map_location="cpu")
    if isinstance(checkpoint, dict):
        for key in ("params_ema", "params", "state_dict"):
            if key in checkpoint:
                return checkpoint[key]
    return checkpoint


def load_pytorch_model(pth_path: Path) -> RRDBNet:
    model = build_model()
    state_dict = load_state_dict(pth_path)
    model.load_state_dict(state_dict, strict=True)
    model.eval()
    return model


def export_onnx(model: RRDBNet, output_path: Path, sample_size: int, opset: int) -> None:
    output_path.parent.mkdir(parents=True, exist_ok=True)
    dummy = torch.randn(1, 3, sample_size, sample_size, dtype=torch.float32)

    with torch.no_grad():
        torch.onnx.export(
            model,
            dummy,
            output_path,
            export_params=True,
            opset_version=opset,
            do_constant_folding=True,
            input_names=["input"],
            output_names=["output"],
            dynamic_axes={
                "input": {2: "height", 3: "width"},
                "output": {2: "out_height", 3: "out_width"},
            },
        )


def validate_onnx(onnx_path: Path) -> None:
    model = onnx.load(onnx_path)
    onnx.checker.check_model(model)
    ort.InferenceSession(str(onnx_path), providers=["CPUExecutionProvider"])


def image_to_tensor(image_path: Path, size: int) -> np.ndarray:
    image = Image.open(image_path).convert("RGB")
    image.thumbnail((size, size), Image.Resampling.LANCZOS)

    # Center-crop to a multiple of 4 for stable super-resolution dimensions.
    width = max(4, image.width - image.width % 4)
    height = max(4, image.height - image.height % 4)
    left = (image.width - width) // 2
    top = (image.height - height) // 2
    image = image.crop((left, top, left + width, top + height))

    data = np.asarray(image).astype(np.float32) / 255.0
    return np.transpose(data, (2, 0, 1))[None, ...]


def compare_outputs(model: RRDBNet, onnx_path: Path, image_path: Path, size: int) -> dict:
    input_tensor = image_to_tensor(image_path, size)

    started_at = time.perf_counter()
    with torch.no_grad():
        torch_output = model(torch.from_numpy(input_tensor)).cpu().numpy()
    torch_ms = (time.perf_counter() - started_at) * 1000

    session = ort.InferenceSession(str(onnx_path), providers=["CPUExecutionProvider"])
    input_name = session.get_inputs()[0].name
    output_name = session.get_outputs()[0].name

    started_at = time.perf_counter()
    onnx_output = session.run([output_name], {input_name: input_tensor})[0]
    onnx_ms = (time.perf_counter() - started_at) * 1000

    abs_diff = np.abs(torch_output - onnx_output)
    return {
        "input_shape": list(input_tensor.shape),
        "torch_output_shape": list(torch_output.shape),
        "onnx_output_shape": list(onnx_output.shape),
        "max_abs_diff": float(abs_diff.max()),
        "mean_abs_diff": float(abs_diff.mean()),
        "torch_cpu_ms": round(torch_ms, 2),
        "onnx_cpu_ms": round(onnx_ms, 2),
    }


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Export Real-ESRGAN RRDBNet .pth checkpoint to ONNX.")
    parser.add_argument("--pth", type=Path, default=Path("models_data/realesrgan_cats_best.pth"))
    parser.add_argument("--onnx", type=Path, default=Path("models_data/realesrgan_cats_best.onnx"))
    parser.add_argument("--test-image", type=Path, default=Path("../test_photo/test.png"))
    parser.add_argument("--sample-size", type=int, default=64)
    parser.add_argument("--compare-size", type=int, default=96)
    parser.add_argument("--opset", type=int, default=17)
    parser.add_argument("--skip-compare", action="store_true")
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    pth_path = args.pth.resolve()
    onnx_path = args.onnx.resolve()
    test_image = args.test_image.resolve()

    if not pth_path.exists():
        raise FileNotFoundError(f"PTH checkpoint not found: {pth_path}")

    model = load_pytorch_model(pth_path)
    export_onnx(model, onnx_path, args.sample_size, args.opset)
    validate_onnx(onnx_path)

    report = {
        "pth": str(pth_path),
        "onnx": str(onnx_path),
        "onnx_size_mb": round(onnx_path.stat().st_size / 1024 / 1024, 2),
        "opset": args.opset,
        "export_sample_shape": [1, 3, args.sample_size, args.sample_size],
        "validated_with": {
            "onnx": onnx.__version__,
            "onnxruntime": ort.__version__,
            "torch": torch.__version__,
            "providers": ort.get_available_providers(),
        },
        "limitations": [
            "The exported ONNX graph accepts NCHW float32 RGB tensors normalized to [0, 1].",
            "Height and width are dynamic, but large images should be tiled or resized before inference.",
            "This export covers the RRDBNet network only; image decoding, preprocessing, tiling and postprocessing stay in the backend.",
            "The current verification uses CPUExecutionProvider. GPU requires an ONNX Runtime GPU build and compatible CUDA runtime.",
            "Small numerical differences between PyTorch and ONNX Runtime are expected.",
        ],
    }

    if not args.skip_compare and test_image.exists():
        report["comparison"] = compare_outputs(model, onnx_path, test_image, args.compare_size)
    elif not args.skip_compare:
        report["comparison_skipped"] = f"Test image not found: {test_image}"

    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()