"""
Fine-tune MobileNetV3-Small on a PlantVillage subset and export a TFLite model for the app.

Usage (Python 3.10-3.12, `pip install tensorflow pillow`):
    python ml/train_tflite.py --data "D:/datasets/PlantVillage/color" --out app/src/main/assets

--data must contain one folder per class, named exactly like the lines in ml/classes.txt
(the standard PlantVillage "color" folder names, e.g. Tomato___Early_blight).

Outputs (copy into app/src/main/assets/):
    plant_disease.tflite   input float32 [1,224,224,3] RAW 0..255 pixels (preprocessing is inside the model)
    labels.txt             one class per line, same order as the model output
"""
import argparse
import pathlib

import tensorflow as tf

ap = argparse.ArgumentParser()
ap.add_argument("--data", required=True)
ap.add_argument("--out", default="app/src/main/assets")
ap.add_argument("--epochs", type=int, default=8)
ap.add_argument("--size", type=int, default=224)
args = ap.parse_args()

here = pathlib.Path(__file__).parent
classes = [l.strip() for l in (here / "classes.txt").read_text().splitlines() if l.strip()]
size = (args.size, args.size)

common = dict(labels="inferred", label_mode="int", class_names=classes, image_size=size,
              batch_size=32, validation_split=0.15, seed=1)
train = tf.keras.utils.image_dataset_from_directory(args.data, subset="training", **common)
val = tf.keras.utils.image_dataset_from_directory(args.data, subset="validation", **common)
train = train.prefetch(tf.data.AUTOTUNE)
val = val.prefetch(tf.data.AUTOTUNE)

# PlantVillage is lab-style (plain background). Heavy augmentation helps a little with
# real field photos, but you SHOULD add field images (see README) for real-world accuracy.
aug = tf.keras.Sequential([
    tf.keras.layers.RandomFlip("horizontal_and_vertical"),
    tf.keras.layers.RandomRotation(0.25),
    tf.keras.layers.RandomZoom(0.25),
    tf.keras.layers.RandomContrast(0.3),
    tf.keras.layers.RandomBrightness(0.3, value_range=(0, 255)),
])

base = tf.keras.applications.MobileNetV3Small(
    input_shape=size + (3,), include_top=False, weights="imagenet", pooling="avg",
    include_preprocessing=True)  # expects raw 0..255
base.trainable = False

inp = tf.keras.Input(shape=size + (3,), dtype="float32")
x = aug(inp)
x = base(x)
x = tf.keras.layers.Dropout(0.25)(x)
out = tf.keras.layers.Dense(len(classes), activation="softmax")(x)
model = tf.keras.Model(inp, out)

model.compile(optimizer=tf.keras.optimizers.Adam(1e-3),
              loss="sparse_categorical_crossentropy", metrics=["accuracy"])
model.fit(train, validation_data=val, epochs=args.epochs)

# Fine-tune the top of the backbone.
base.trainable = True
for layer in base.layers[:-30]:
    layer.trainable = False
model.compile(optimizer=tf.keras.optimizers.Adam(1e-4),
              loss="sparse_categorical_crossentropy", metrics=["accuracy"])
model.fit(train, validation_data=val, epochs=max(2, args.epochs // 2))

conv = tf.lite.TFLiteConverter.from_keras_model(model)
conv.optimizations = [tf.lite.Optimize.DEFAULT]  # dynamic-range int8 weights, float I/O
tflite = conv.convert()

out_dir = pathlib.Path(args.out)
out_dir.mkdir(parents=True, exist_ok=True)
(out_dir / "plant_disease.tflite").write_bytes(tflite)
(out_dir / "labels.txt").write_text("\n".join(classes) + "\n", encoding="utf-8")
print("Wrote", out_dir / "plant_disease.tflite", f"({len(tflite)/1e6:.1f} MB)")
