package com.github.giacomeglio.liblogcallback;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class ExceptionActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exception);
        TextView tv = findViewById(R.id.error);
        tv.setText(getIntent().getStringExtra("error"));
    }
}