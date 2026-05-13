package com.github.giacomeglio.liblogcallback;


import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class LogActivity extends AppCompatActivity {
    private LogSingleton singleton;
    private final ActivityResultLauncher<Intent> mStartForResult = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                @Override
                public void onActivityResult(ActivityResult result) {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        Intent intent = result.getData();
                        Uri uri = intent.getData();
                        if (uri != null) {
                            writeFile(uri);
                        }
                    }
                }
            });

    private CustomAdapter customAdapter;
    private long minDate;
    private long time = 0;
    private String priority = "";
    private String like = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
        setContentView(R.layout.activity_log);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        customAdapter = new CustomAdapter(new ArrayList<>());
        recyclerView.setAdapter(customAdapter);
        singleton = LogSingleton.getInstance();
        List<MyLog> queue = singleton.getQueue();
        if (!queue.isEmpty()) {
            minDate = queue.get(queue.size() - 1).getTime();
            for (int i = queue.size() - 1; i >= 0; i--) {
                MyLog model = queue.get(i);
                updateLog(model);
            }
        }
        long currentTime = queue.isEmpty() ? System.currentTimeMillis() : queue.get(0).getTime();
        singleton.addLogViewListener(new LogSingleton.LogViewListener() {
            @Override
            public void onLogView(MyLog model) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (model.getTime() > currentTime) {
                            updateLog(model);
                        }
                    }
                });
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.options_menu, menu);
        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                like = query;
                performSearch();
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (TextUtils.isEmpty(newText)) {
                    if (!searchView.hasFocus() && !searchView.isIconified()) {
                        like = "";
                        performSearch();
                    }
                }
                return false;
            }
        });
        MenuItem spinnerItem = menu.findItem(R.id.action_spinner);
        int minimumPriority = singleton.getMinimumPriority();
        if (minimumPriority == 8) {
            searchItem.setVisible(false);
            spinnerItem.setVisible(false);
            menu.findItem(R.id.action_time).setVisible(false);
        } else {
            Spinner spinner = (Spinner) spinnerItem.getActionView();
            ArrayAdapter<String> adapter = getStringArrayAdapter();
            if (adapter.getCount() == 1) {
                spinner.setBackground(null);
            }
            spinner.setAdapter(adapter);
            spinner.setSelection(0, false);
            spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    priority = parent.getSelectedItem().toString().substring(0, 1).trim();
                    performSearch();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        }
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_log) {
            createFile();
            return true;
        } else if (itemId == R.id.action_time) {
            DatePickerFragment newFragment = new DatePickerFragment(minDate);
            newFragment.addTimeClickListener(new DatePickerFragment.TimeClickListener() {
                @Override
                public void onTimeClick(long millis) {
                    time = millis;
                    performSearch();
                }
            });
            newFragment.show(getSupportFragmentManager(), "datePicker");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @NonNull
    private ArrayAdapter<String> getStringArrayAdapter() {
        int minimumPriority = singleton.getMinimumPriority();
        List<String> items = new ArrayList<>();
        String[] strings = {"VERBOSE", "DEBUG", "INFO", "WARN", "ERROR", "ASSERT"};
        items.addAll(Arrays.asList(strings).subList(minimumPriority == 1 ? 0 : minimumPriority - 2, strings.length));
        if (items.size() > 1) {
            items.add(0, "\rALL");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        if (items.size() > 1) {
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        }
        return adapter;
    }

    private void zipFile(File fileToZip, String fileName, ZipOutputStream zipOut) throws IOException {
        if (fileToZip.isHidden()) {
            return;
        }
        if (fileToZip.isDirectory()) {
            if (fileName.endsWith("/")) {
                zipOut.putNextEntry(new ZipEntry(fileName));
                zipOut.closeEntry();
            } else {
                zipOut.putNextEntry(new ZipEntry(fileName + "/"));
                zipOut.closeEntry();
            }
            File[] children = fileToZip.listFiles();
            for (File childFile : children) {
                zipFile(childFile, fileName + "/" + childFile.getName(), zipOut);
            }
            return;
        }
        FileInputStream fis = new FileInputStream(fileToZip);
        ZipEntry zipEntry = new ZipEntry(fileName);
        zipOut.putNextEntry(zipEntry);
        byte[] bytes = new byte[1024];
        int length;
        while ((length = fis.read(bytes)) >= 0) {
            zipOut.write(bytes, 0, length);
        }
        fis.close();
    }

    private void writeFile(Uri uri) {
        try {
            OutputStream fos = getContentResolver().openOutputStream(uri);
            ZipOutputStream zipOut = new ZipOutputStream(fos);
            File fileToZip = singleton.getDir();
            zipFile(fileToZip, fileToZip.getName(), zipOut);
            zipOut.close();
            fos.close();
        } catch (IOException ignored) {
        }
    }

    private void createFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, singleton.getDir().getName() + ".zip");
        mStartForResult.launch(intent);
    }

    private void performSearch() {
        customAdapter.filterPriority(time, priority, like);
    }

    private void updateLog(MyLog model) {
        if (time == 0 || model.getTime() >= time) {
            if (priority.isEmpty() || model.getPriority().equals(priority)) {
                if (like.isEmpty() || model.getTag().toUpperCase().contains(like.toUpperCase()) || model.getMsg().toUpperCase().contains(like.toUpperCase())) {
                    customAdapter.updateLog(model);
                }
            }
        }
    }
}