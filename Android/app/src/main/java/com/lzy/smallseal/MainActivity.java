package com.lzy.smallseal;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private final ArrayList<String> chars = new ArrayList<>();
    private final HashMap<Character, List<String>> entries = new HashMap<>();
    private int index = 0;
    private int face = 0;

    private Typeface sealFont;
    private Typeface normalFont;

    private ImageView imageView;
    private GestureDetector gestureDetector;
    private ClipboardManager clipboard;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        imageView = new ImageView(this);
        setContentView(imageView);

        clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);

        normalFont = Typeface.createFromAsset(getAssets(), "FZXKTK.TTF");

        gestureDetector = new GestureDetector(this, new GestureListener());

        load(false);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 0, 0, R.string.seal);
        menu.add(0, 1, 1, R.string.oracle);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        load(item.getItemId() == 1);
        return true;
    }

    private void load(boolean oracle) {
        sealFont = Typeface.createFromAsset(getAssets(), oracle ? "FZJIAGW.TTF" : "FZXZTK.TTF");

        chars.clear();
        entries.clear();
        index = 0;
        face = 0;

        try {
            InputStream is = getAssets().open(oracle ? "oracle.txt" : "seal.txt");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String entry;
            while ((entry = reader.readLine()) != null) {
                chars.add(entry);
                for (char c : entry.toCharArray()) {
                    entries.computeIfAbsent(c, k -> new ArrayList<>()).add(entry);
                }
            }
            Collections.shuffle(chars);
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        show();
    }

    private String getChar() {
        String entry = chars.get(index);
        return String.valueOf(entry.charAt(face == 0 ? 0 : face - 1));
    }

    private void show() {
        String text = getChar();

        Bitmap bitmap = Bitmap.createBitmap(500, 500, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setTextSize(face == 0 ? 350 : 300);
        paint.setTypeface(face == 0 ? sealFont : normalFont);

        float textWidth = paint.measureText(text);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float textHeight = fm.bottom - fm.top;

        float x = (bitmap.getWidth() - textWidth) / 2;
        float y = (bitmap.getHeight() - textHeight) / 2 - fm.top;

        canvas.drawText(text, x, y, paint);

        imageView.setImageBitmap(bitmap);
    }

    private void switchFace(int step) {
        int count = chars.get(index).length() + 1;
        face = (face + step + count) % count;
    }

    private void slide(boolean left) {
        if (left) {
            index--;
            if (index < 0) index = chars.size() - 1;
        } else {
            index++;
            if (index >= chars.size()) index = 0;
        }
        face = 0;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        gestureDetector.onTouchEvent(event);
        return true;
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onSingleTapConfirmed(MotionEvent e) {
            switchFace(1);
            show();
            return true;
        }

        @Override
        public void onLongPress(MotionEvent e) {
            String text = getChar();
            ClipData clip = ClipData.newPlainText("char", text);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(MainActivity.this, text, Toast.LENGTH_SHORT).show();
        }

        @Override
        public boolean onDoubleTap(MotionEvent e) {
            String pasted = "";
            if (clipboard.hasPrimaryClip()) {
                ClipData clip = clipboard.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    String text = clip.getItemAt(0).coerceToText(MainActivity.this).toString();
                    int i = 1;
                    for (char c : text.toCharArray()) {
                        if (c > 127) {
                            pasted += c;
                            List<String> found = entries.getOrDefault(c, Arrays.asList(String.valueOf(c)));
                            chars.addAll(index + i, found);
                            i += found.size();
                        }
                    }
                    if (i > 1) {
                        index++;
                        face = 0;
                        show();
                    }
                }
            }
            Toast.makeText(MainActivity.this, pasted.isEmpty() ? "Nothing" : pasted, Toast.LENGTH_SHORT).show();
            return true;
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
            if (Math.abs(velocityY) > Math.abs(velocityX)) {
                switchFace(velocityY > 0 ? 1 : -1);
            } else {
                slide(velocityX > 0);
            }
            show();
            return true;
        }
    }
}
