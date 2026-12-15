package pl.warstwa.app.data.repository;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import pl.warstwa.app.domain.PhotoSizing;

/** Dekoduje zdjęcie z Uri, obraca zgodnie z EXIF i zmniejsza do maksymalnego boku przed wysyłką. */
public final class PhotoEncoder {

    private final ContentResolver resolver;

    public PhotoEncoder(Context context) {
        this.resolver = context.getApplicationContext().getContentResolver();
    }

    public byte[] encodeJpeg(Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = resolver.openInputStream(uri)) {
            if (stream == null) {
                throw new IOException("Nie można otworzyć pliku zdjęcia");
            }
            BitmapFactory.decodeStream(stream, null, bounds);
        }

        int rotation = readRotation(uri);
        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inSampleSize = PhotoSizing.sampleSize(bounds.outWidth, bounds.outHeight, PhotoSizing.MAX_SIDE);

        Bitmap decoded;
        try (InputStream stream = resolver.openInputStream(uri)) {
            if (stream == null) {
                throw new IOException("Nie można wczytać zdjęcia");
            }
            decoded = BitmapFactory.decodeStream(stream, null, decodeOptions);
        }
        if (decoded == null) {
            throw new IOException("Nieobsługiwany format obrazu");
        }

        Bitmap transformed = applyTransform(decoded, rotation);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        transformed.compress(Bitmap.CompressFormat.JPEG, 86, out);
        if (transformed != decoded) {
            transformed.recycle();
        }
        decoded.recycle();
        return out.toByteArray();
    }

    private int readRotation(Uri uri) {
        try (InputStream stream = resolver.openInputStream(uri)) {
            if (stream == null) {
                return 0;
            }
            ExifInterface exif = new ExifInterface(stream);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            return PhotoSizing.rotationDegrees(orientation);
        } catch (IOException e) {
            return 0;
        }
    }

    private static Bitmap applyTransform(Bitmap source, int rotationDegrees) {
        float scale = PhotoSizing.scale(source.getWidth(), source.getHeight(), PhotoSizing.MAX_SIDE);
        if (scale == 1f && rotationDegrees == 0) {
            return source;
        }
        Matrix matrix = new Matrix();
        if (scale < 1f) {
            matrix.postScale(scale, scale);
        }
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees);
        }
        return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }
}