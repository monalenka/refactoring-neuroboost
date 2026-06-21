# Neuroboost backend

The repository contains two backend variants:

- `backend/app`: Python/FastAPI backend using ONNX Runtime.
- `backend/src`: Java/Spring Boot backend for the target ONNX architecture from `docs`.

For detailed architecture overview, C4 diagrams, and non-functional requirements, see [`docs/README.md`](docs/README.md).

---


## Python ONNX Backend

Use this variant to run the exported `realesrgan_cats_best.onnx` model.

Install dependencies:

```powershell
cd backend
pip install -r requirements.txt
```

Run:

```powershell
uvicorn main:app --reload --app-dir app
```

Open:

```text
http://127.0.0.1:8000/docs
http://127.0.0.1:8000/health
```

Upload an image:

```powershell
Invoke-RestMethod `
  -Uri "http://127.0.0.1:8000/enhance?model_id=cats-finetuned&outscale=4&max_size=800" `
  -Method Post `
  -Form @{
    file = Get-Item "C:\path\to\cat.png"
  } `
  -OutFile "result.png"
```

Expected ONNX path:

```text
backend/models_data/realesrgan_cats_best.onnx
```

Or set it explicitly:

```powershell
$env:CATS_MODEL_PATH="C:\Users\Lenovo\Desktop\тгу\OPPPO\neuroboost\backend\models_data\realesrgan_cats_best.onnx"
uvicorn main:app --reload --app-dir app
```

## Java ONNX Backend

Java/Spring Boot backend for image super-resolution according to the architecture in `docs`.

It uses ONNX Runtime Java and expects ONNX model files in `backend/models_data`.

The fine-tuned PyTorch checkpoint realesrgan_cats_best.pth must be converted to ONNX before ONNX Runtime inference. The default path expected by the backend is `backend/models_data/realesrgan_cats_best.onnx`.

Build the backend:

```powershell
cd backend
mvn clean package
```

Run:

```powershell
java -jar target/neuroboost-backend-0.1.0.jar
```
The API starts on `http://127.0.0.1:8000`.


### API
All endpoints except `/auth/**`, `/health` and `/models` require JWT authentication.
The frontend automatically adds the token in the `Authorization` header.

Health and model registry:

```powershell
Invoke-RestMethod http://127.0.0.1:8000/health
Invoke-RestMethod http://127.0.0.1:8000/models
```

Synchronous enhancement endpoint, compatible with the current Angular frontend:

```powershell
Invoke-WebRequest `
  -Uri "http://127.0.0.1:8000/enhance?model_id=cats-finetuned&outscale=4&max_size=800" `
  -Method Post `
  -Form @{
    file = Get-Item "C:\path\to\cat.png"
  } `
  -OutFile "result.png"
```

Upload an image for asynchronous processing:

```powershell
Invoke-RestMethod `
  -Uri "http://127.0.0.1:8000/upload" `
  -Method Post `
  -Form @{
    model_id = "cats-finetuned"
    file = Get-Item "C:\path\to\cat.png"
  }
```

Check task status:

```powershell
Invoke-RestMethod http://127.0.0.1:8000/status/<taskId>
```

Download result:

```powershell
Invoke-WebRequest `
  -Uri "http://127.0.0.1:8000/download/<taskId>" `
  -OutFile "result.png"
```

### Models

Model paths are configured in:

```text
backend/src/main/resources/application.yml
```

Default models:

- `baseline`: `backend/models_data/RealESRGAN_x4plus.onnx`
- `cats-finetuned`: `backend/models_data/realesrgan_cats_best.onnx`


# Frontend (Angular)

Install dependencies:  
```
cd frontend
npm install
```

Run dev server:  
```powershell
ng serve
```

Open `http://localhost:4200`. Backend must be running on `http://localhost:8000`.

Build for production: `ng build`

For full stack: start backend first (see above), then `ng serve`.