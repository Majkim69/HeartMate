# ML — Dự đoán nguy cơ bệnh tim mạch

Phần học máy của HeartMate (Đồ án cơ sở 4). Mô hình huấn luyện ở đây được xuất sang
TensorFlow Lite và chạy trực tiếp trên điện thoại trong màn hình **Sức khỏe tim mạch**.

| Đường dẫn | Nội dung |
|---|---|
| `heart_disease_prediction.ipynb` | Notebook đầy đủ: phân tích từng cột → tiền xử lý (missing, trùng, ngoại lai) → EDA đơn biến / nhị biến → Logistic Regression + MLP → xuất TFLite → form nhập thông số |
| `data/cardio_train.csv` | Cardiovascular Disease Dataset (Kaggle, S. Ulianova; 70 000 dòng, phân tách bằng `;`) |
| `figures/` | Biểu đồ dùng cho báo cáo |
| `export/heart_disease_model.tflite` | Mô hình MLP đã chuyển đổi (≈6 KB) — bản sao nằm ở `app/src/main/assets/` |
| `export/heart_model_meta.json` | Thứ tự đặc trưng, mean/std chuẩn hoá, kết quả đánh giá |

## Dữ liệu sau làm sạch

70 000 dòng → xóa 24 dòng trùng → xóa 1 456 dòng huyết áp / chiều cao / cân nặng phi thực tế → xóa 21 dòng BMI vô lý → **68 499 dòng**.

## Kết quả trên tập test (13 700 mẫu)

| Mô hình | Accuracy | Precision | Recall | F1 | ROC-AUC |
|---|---|---|---|---|---|
| Logistic Regression | 0.728 | 0.753 | 0.670 | 0.709 | 0.796 |
| **MLP (Keras) — triển khai** | **0.735** | 0.754 | 0.689 | 0.720 | **0.805** |

## Chạy trên Google Colab

1. Mở https://colab.research.google.com → File → Upload notebook → chọn `heart_disease_prediction.ipynb`.
2. Runtime → Run all. Ô đầu tiên hỏi tải file: chọn `data/cardio_train.csv` (hoặc tải từ Kaggle).
3. Sau khi chạy xong, tải `export/heart_disease_model.tflite` và `export/heart_model_meta.json` từ thanh Files bên trái.

## Chạy lại

```bash
cd ml
pip install -r requirements.txt ipywidgets
jupyter nbconvert --to notebook --execute --inplace heart_disease_prediction.ipynb
cp export/heart_disease_model.tflite ../app/src/main/assets/
```

Nếu huấn luyện lại, nhớ cập nhật mảng `mean`/`std` trong
`app/src/main/java/com/example/healthmate/ai/HeartDiseasePredictor.kt` theo `export/heart_model_meta.json`
(notebook in sẵn dòng Kotlin để dán).
