package app.extugram;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;

/**
 * Значок Extugram рядом с ником. Это только оформление: его рисует само приложение,
 * на сервер Telegram ничего не отправляется, поэтому в других клиентах значка нет.
 *
 * Кому показывать значок, перечислено в файле badges.txt репозитория, из которого собран APK
 * (по одному Telegram ID в строке, после # можно писать комментарий).
 */
public final class ExtuBadge {

    // Обе строки заполняет patch.py во время сборки.
    private static final String LIST_URL = "https://raw.githubusercontent.com/usupzhopa554-spec/extugram-app/HEAD/badges.txt";
    private static final String BUILT_IN = "5740475721";

    private static final String PREFS = "extugram_badge";
    private static final String KEY_IDS = "ids";
    private static final long REFRESH_MS = 30 * 60 * 1000L;
    private static final int MAX_BYTES = 64 * 1024;

    private static volatile HashSet<Long> ids;
    private static volatile long nextRefresh;

    private ExtuBadge() {
    }

    public static boolean has(long userId) {
        if (userId <= 0) {
            return false;
        }
        HashSet<Long> current = ids;
        if (current == null) {
            current = load();
        }
        refreshIfStale();
        return current.contains(userId);
    }

    public static Drawable create() {
        return new Icon(AndroidUtilities.dp(20));
    }

    public static void showInfo(BaseFragment fragment) {
        BulletinFactory factory = fragment == null ? null : BulletinFactory.of(fragment);
        if (factory != null) {
            factory.createSimpleBulletin(R.raw.info, org.telegram.messenger.LocaleController.getString(R.string.ExtuBadgeInfo)).show();
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static synchronized HashSet<Long> load() {
        if (ids == null) {
            ids = parse(prefs().getString(KEY_IDS, BUILT_IN));
        }
        return ids;
    }

    static HashSet<Long> parse(String text) {
        HashSet<Long> result = new HashSet<>();
        for (String line : text.split("[\n,]")) {
            int comment = line.indexOf('#');
            String value = (comment >= 0 ? line.substring(0, comment) : line).trim();
            if (value.matches("[0-9]{1,18}")) {
                result.add(Long.parseLong(value));
            }
        }
        return result;
    }

    private static void refreshIfStale() {
        long now = SystemClock.elapsedRealtime();
        if (LIST_URL.isEmpty() || now < nextRefresh) {
            return;
        }
        synchronized (ExtuBadge.class) {
            if (now < nextRefresh) {
                return;
            }
            nextRefresh = now + REFRESH_MS;
        }
        new Thread(ExtuBadge::download, "extugram-badges").start();
    }

    /** При любой ошибке остаётся прежний список. */
    private static void download() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(LIST_URL).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return;
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream input = connection.getInputStream()) {
                byte[] buffer = new byte[4096];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    bytes.write(buffer, 0, read);
                    if (bytes.size() > MAX_BYTES) {
                        return;
                    }
                }
            }
            HashSet<Long> fresh = parse(bytes.toString("UTF-8"));
            StringBuilder saved = new StringBuilder();
            for (Long id : fresh) {
                saved.append(id).append('\n');
            }
            prefs().edit().putString(KEY_IDS, saved.toString()).apply();
            ids = fresh;
        } catch (Exception e) {
            org.telegram.messenger.FileLog.e(e, false);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** Четырёхлучевая искра с наклонённой орбитой, как на значке приложения. */
    private static final class Icon extends Drawable {

        // Координаты в сетке 62×62 с центром (54, 54), та же, что у значков приложения.
        private static final float GRID = 62f;

        private final int size;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path spark = new Path();
        private final Path orbit = new Path();

        Icon(int size) {
            this.size = size;
            spark.moveTo(54, 27);
            spark.quadTo(58, 50, 81, 54);
            spark.quadTo(58, 58, 54, 81);
            spark.quadTo(50, 58, 27, 54);
            spark.quadTo(50, 50, 54, 27);
            spark.close();

            Path inner = new Path();
            orbit.addOval(new RectF(54 - 31, 54 - 13, 54 + 31, 54 + 13), Path.Direction.CW);
            inner.addOval(new RectF(54 - 27, 54 - 9.5f, 54 + 27, 54 + 9.5f), Path.Direction.CCW);
            orbit.addPath(inner);
            Matrix tilt = new Matrix();
            tilt.setRotate(-20, 54, 54);
            orbit.transform(tilt);

            fill.setShader(new LinearGradient(26, 80, 82, 28,
                    new int[]{0xFF33A6FF, 0xFF7C6CFF, 0xFFCB66FF}, null, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            float scale = Math.min(getBounds().width(), getBounds().height()) / GRID;
            canvas.save();
            canvas.translate(getBounds().exactCenterX(), getBounds().exactCenterY());
            canvas.scale(scale, scale);
            canvas.translate(-54, -54);
            canvas.drawPath(orbit, fill);
            canvas.drawPath(spark, fill);
            canvas.restore();
        }

        @Override
        public int getIntrinsicWidth() {
            return size;
        }

        @Override
        public int getIntrinsicHeight() {
            return size;
        }

        @Override
        public void setAlpha(int alpha) {
            if (fill.getAlpha() != alpha) {
                fill.setAlpha(alpha);
                invalidateSelf();
            }
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            // Приложение перекрашивает статусы в цвет темы, а у значка свой градиент.
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
