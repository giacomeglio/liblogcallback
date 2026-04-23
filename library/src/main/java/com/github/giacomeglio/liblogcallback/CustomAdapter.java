package com.github.giacomeglio.liblogcallback;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CustomAdapter extends RecyclerView.Adapter<CustomAdapter.ViewHolder> {

    private final List<MyLog> queue = new ArrayList<>();
    private List<MyLog> dataSet;

    public CustomAdapter(List<MyLog> dataSet) {
        this.dataSet = dataSet;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup, int viewType) {
        View view = LayoutInflater.from(viewGroup.getContext())
                .inflate(R.layout.text_row_log, viewGroup, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, final int position) {
        MyLog model = dataSet.get(position);
        viewHolder.getTextView().setText(model.toSpannableString());
    }

    @Override
    public int getItemCount() {
        return dataSet.size();
    }

    public void updateLog(MyLog model) {
        queue.add(0, model);
        dataSet.add(0, model);
        notifyDataSetChanged();
    }

    public void filterPriority(long time, String priority, String like) {
        List<MyLog> filtered;
        if (time == 0 && priority.isEmpty() && like.isEmpty()) {
            filtered = queue;
        } else {
            Stream<MyLog> stream = queue.stream();
            if (time > 0) {
                stream = stream.filter(model -> model.getTime() >= time);
            }
            if (!priority.isEmpty()) {
                stream = stream.filter(model -> model.getPriority().equals(priority));
            }
            if (!like.isEmpty()) {
                stream = stream.filter(model -> model.getTag().toUpperCase().contains(like.toUpperCase()) || model.getMsg().toUpperCase().contains(like.toUpperCase()));
            }
            filtered = stream.collect(Collectors.toList());
        }
        dataSet = filtered;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView textView;

        public ViewHolder(View view) {
            super(view);
            textView = view.findViewById(R.id.textView);
        }

        public TextView getTextView() {
            return textView;
        }
    }
}
