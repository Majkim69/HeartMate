# ML — Dự đoán nguy cơ bệnh tim mạch

Phần học máy của HealthMate (Đồ án cơ sở 4). Mô hình huấn luyện ở đây được xuất sang
TensorFlow Lite và chạy trực tiếp trên điện thoại trong màn hình **Sức khỏe tim mạch**.

| Đường dẫn | Nội dung |
|---|---|
| `heart_disease_prediction.ipynb` | Notebook đầy đủ: EDA → tiền xử lý → so sánh 6 mô hình → xuất TFLite |
| `data/cardio_train.csv` | Cardiovascular Disease Dataset (Kaggle, 70 000 mẫu, phân tách bằng `;`) |
| `figures/` | Biểu đồ dùng cho báo cáo (EDA, tương quan, ROC, ma trận nhầm lẫn, feature importance) |
| `export/heart_disease_model.tflite` | Mô hình MLP đã chuyển đổi (≈6 KB) — bản sao nằm ở `app/src/main/assets/` |
| `export/heart_model_meta.json` | Thứ tự đặc trưng, mean/std chuẩn hoá, kết quả đánh giá |

## Kết quả trên tập test (12 941 mẫu)

| Mô hình | Accuracy | Precision | Recall | F1 | ROC-AUC |
|---|---|---|---|---|---|
| XGBoost | 0.733 | 0.753 | 0.709 | 0.730 | **0.800** |
| Random Forest | 0.733 | 0.759 | 0.696 | 0.726 | 0.799 |
| **MLP (Keras) — triển khai** | **0.734** | 0.757 | 0.701 | 0.728 | 0.799 |
| Decision Tree | 0.730 | 0.756 | 0.694 | 0.724 | 0.793 |
| Logistic Regression | 0.726 | 0.753 | 0.687 | 0.719 | 0.791 |
| KNN (k=25) | 0.719 | 0.740 | 0.690 | 0.714 | 0.779 |

## Chạy lại

```bash
cd ml
pip install -r requirements.txt
jupyter nbconvert --to notebook --execute --inplace heart_disease_prediction.ipynb
cp export/heart_disease_model.tflite ../app/src/main/assets/
```

Nếu huấn luyện lại, nhớ cập nhật mảng `mean`/`std` trong
`app/src/main/java/com/example/healthmate/ai/HeartDiseasePredictor.kt` theo `export/heart_model_meta.json`
(notebook in sẵn dòng Kotlin để dán).
