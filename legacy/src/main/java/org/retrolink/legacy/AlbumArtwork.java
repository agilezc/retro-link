package org.retrolink.legacy;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** Shared opaque, aspect-preserving artwork rendering for both themes. */
final class AlbumArtwork {
 private AlbumArtwork() {}
 static void draw(Canvas canvas, Bitmap bitmap, RectF bounds) {
  if (bitmap == null || bitmap.isRecycled() || bounds.isEmpty()) return;
  Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  paint.setAlpha(255);
  float scale = Math.max(bounds.width() / bitmap.getWidth(), bounds.height() / bitmap.getHeight());
  float width = bitmap.getWidth() * scale, height = bitmap.getHeight() * scale;
  int saved = canvas.save();
  canvas.clipRect(bounds);
  canvas.drawBitmap(bitmap, null, new RectF(bounds.centerX() - width / 2,
    bounds.centerY() - height / 2, bounds.centerX() + width / 2,
    bounds.centerY() + height / 2), paint);
  canvas.restoreToCount(saved);
 }
}
