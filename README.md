# Neuroboost: приложение для увеличения разрешения и качества изображений с fine-tune на домене "фотографии кошек"

Как запустить и проверить бэкенд:

1. Установить зависимости

```
pip install -r requirements.txt
```

2. Скачать веса модели RealESRGAN по [ссылке](https://github.com/xinntao/Real-ESRGAN/releases/download/v0.1.0/RealESRGAN_x4plus.pth) и положить в папку backend/models_data

3. Запустить и проверить доступность/работоспособность эндпоинта `/enhance` по ссылке `http://localhost:8000/docs`

```
uvicorn main:app --reload
```