package com.example.agrosmartapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.widget.NumberPicker;

public class CustomNumberPicker extends NumberPicker {

    private int highlightColor = Color.parseColor("#EFF5F5");

    public CustomNumberPicker(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Paint paint = new Paint();
        paint.setColor(highlightColor);
        paint.setStyle(Paint.Style.FILL);

        int width = getWidth();
        int height = getHeight() / 3;

        canvas.drawRect(0, height, width, height * 2, paint);

        super.onDraw(canvas);
    }
}
