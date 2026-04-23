package com.github.giacomeglio.liblogcallback;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.widget.DatePicker;
import android.widget.TimePicker;

import androidx.fragment.app.DialogFragment;

import java.util.Calendar;

public class DatePickerFragment extends DialogFragment {
    private final long minDate;
    private TimeClickListener mTimeClickListener;

    public DatePickerFragment(long minDate) {
        this.minDate = minDate;
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        final Calendar currentDateTime = Calendar.getInstance();
        int startYear = currentDateTime.get(Calendar.YEAR);
        int startMonth = currentDateTime.get(Calendar.MONTH);
        int startDay = currentDateTime.get(Calendar.DAY_OF_MONTH);
        int startHour = currentDateTime.get(Calendar.HOUR_OF_DAY);
        int startMinute = currentDateTime.get(Calendar.MINUTE);

        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int year, int month, int day) {
                TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(), new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hour, int minute) {
                        Calendar pickedDateTime = Calendar.getInstance();
                        pickedDateTime.set(year, month, day, hour, minute, 0);
                        if (mTimeClickListener != null) {
                            long millis = 1000 * (pickedDateTime.getTimeInMillis() / 1000);
                            mTimeClickListener.onTimeClick(millis);
                        }
                    }
                }, startHour, startMinute, DateFormat.is24HourFormat(getActivity()));
                Calendar dateTime = Calendar.getInstance();
                dateTime.setTimeInMillis(minDate);
                timePickerDialog.updateTime(dateTime.get(Calendar.HOUR_OF_DAY), dateTime.get(Calendar.MINUTE));
                timePickerDialog.show();
            }
        }, startYear, startMonth, startDay);
        DatePicker datePicker = datePickerDialog.getDatePicker();
        datePicker.setMinDate(minDate);
        datePicker.setMaxDate(currentDateTime.getTimeInMillis());
        return datePickerDialog;
    }

    public void addTimeClickListener(TimeClickListener listener) {
        mTimeClickListener = listener;
    }

    public interface TimeClickListener {
        void onTimeClick(long millis);
    }
}
