package com.github.giacomeglio.liblogcallback;

import android.graphics.Color;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;

public class MyLog {
    private Long time;
    private Integer pid;
    private String priority;
    private String tag;
    private String msg;

    public Long getTime() {
        return time;
    }

    public void setTime(Long time) {
        this.time = time;
    }

    public Integer getPid() {
        return pid;
    }

    public void setPid(Integer pid) {
        this.pid = pid;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    @NonNull
    @Override
    public String toString() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(time) + " " + pid + " " + priority + " " + tag + " " + msg;
    }

    public SpannableString toSpannableString() {
        SpannableString outputString = new SpannableString(toString());
        int color;
        switch (priority) {
            case "V":
                color = Color.parseColor("#9E9E9E");
                break;
            case "D":
                color = Color.parseColor("#2196F3");
                break;
            case "I":
                color = Color.parseColor("#4CAF50");
                break;
            case "W":
                color = Color.parseColor("#FFEB3B");
                break;
            case "E":
                color = Color.parseColor("#F44336");
                break;
            default:
                color = Color.parseColor("#B71C1C");
        }
        outputString.setSpan(new ForegroundColorSpan(color), 0, outputString.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return outputString;
    }
}
