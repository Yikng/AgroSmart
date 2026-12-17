package com.example.agrosmartapp;

import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.Fragment;

import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class PlaningCalendar extends Fragment {

    // Firestore
    private FirebaseFirestore db;
    private CollectionReference jobsRef;

    // 维护一个 dateKey => docId 的映射
    private Map<String, String> docIdMap = new HashMap<>();

    // BottomSheetMode
    private enum BottomSheetMode {
        ADD_JOB,
        ADDING_JOB,
        CHECK_JOB,
        EDIT_JOB,
        DONE_JOB,
        REMOVE_JOB
    }

    private Calendar calendarInstance = Calendar.getInstance();
    private BottomSheetBehavior<LinearLayout> bottomSheetBehavior;
    private CoordinatorLayout coordinatorLayout;
    private LinearLayout jobContainer;

    private boolean isKeyboardVisible = false;
    private PlaningCalendar.BottomSheetMode currentMode = PlaningCalendar.BottomSheetMode.ADD_JOB;

    private String currentJobText = "";
    private String currentDateText = "";

    // 用于保存每个日期的任务内容
    private Map<String, String> jobMap = new HashMap<>();
    // 记录某个日期是否完成
    private Map<String, Boolean> jobDoneMap = new HashMap<>();

    private PlaningCalendar.BottomSheetMode previousMode = null;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_planing_calendar, container, false);

        ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle("Crop Planning Calendar");

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).updateNavigationDrawerSelection(R.id.nav_calendar);
        }

        // ====== Initializing the Firestore ======
        db = FirebaseFirestore.getInstance();
        jobsRef = db.collection("CropPlanningJobs"); // 集合名可自定义

        // 获取主界面中各个控件
        GridLayout calendar = view.findViewById(R.id.calendar);
        TextView monthLabel = view.findViewById(R.id.month_label);
        ImageView previousMonth = view.findViewById(R.id.previous_month);
        ImageView nextMonth = view.findViewById(R.id.next_month);
        jobContainer = view.findViewById(R.id.job_container);
        coordinatorLayout = view.findViewById(R.id.main_container);

        updateMonthLabel(monthLabel);

        // ====== 从 Firestore 读取任务 ======
        readAllJobsFromFirebase(() -> {
            generateCalendar(calendar, jobContainer);
        });

        previousMonth.setOnClickListener(v -> {
            calendarInstance.add(Calendar.MONTH, -1);
            updateMonthLabel(monthLabel);
            generateCalendar(calendar, jobContainer);
        });

        nextMonth.setOnClickListener(v -> {
            calendarInstance.add(Calendar.MONTH, 1);
            updateMonthLabel(monthLabel);
            generateCalendar(calendar, jobContainer);
        });

        monthLabel.setOnClickListener(v -> showMonthYearPicker(monthLabel, calendar));

        // Initializing the BottomSheetBehavior
        bottomSheetBehavior = BottomSheetBehavior.from(jobContainer);
        bottomSheetBehavior.setHideable(false);
        bottomSheetBehavior.setFitToContents(false);
        bottomSheetBehavior.setExpandedOffset(2000);

        int peekHeight = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 90, getResources().getDisplayMetrics());
        bottomSheetBehavior.setPeekHeight(peekHeight);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);

        final View rootView = view.findViewById(R.id.main_container);
        rootView.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            Rect r = new Rect();
            rootView.getWindowVisibleDisplayFrame(r);
            int screenHeight = rootView.getRootView().getHeight();
            int heightDiff = screenHeight - r.bottom;

            int baseOffset;
            switch (currentMode) {
                case EDIT_JOB:
                case REMOVE_JOB:
                    baseOffset = 1500;
                    break;
                case ADD_JOB:
                case CHECK_JOB:
                    baseOffset = 1600;
                    break;
                case DONE_JOB:
                    baseOffset = 1700;
                    break;
                case ADDING_JOB:
                default:
                    baseOffset = 700;
                    break;
            }

            if (heightDiff > 200) {
                isKeyboardVisible = true;
                int availableHeight = getAvailableHeight() - heightDiff;
                bottomSheetBehavior.setExpandedOffset(Math.max(availableHeight, baseOffset));
                bottomSheetBehavior.setDraggable(false);
            } else {
                isKeyboardVisible = false;
                bottomSheetBehavior.setExpandedOffset(baseOffset);
                bottomSheetBehavior.setDraggable(true);
            }
        });

        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
            }
        });

        coordinatorLayout.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                if (!isPointInsideView(event.getX(), event.getY(), jobContainer)) {
                    if (bottomSheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED) {
                        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                        return true;
                    }
                }
            }
            return false;
        });
        return view;
    }

    /** 假设你已经有用户登录，可以返回其 usersID */
    private String getCurrentUsersID() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        return (currentUser != null) ? currentUser.getUid() : "";
    }

    /** 从 Firestore 读取所有任务 */
    private void readAllJobsFromFirebase(final Runnable onFinish) {

        jobsRef
                .whereEqualTo("usersID", getCurrentUsersID()) // 只读当前登录用户
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        jobMap.clear();
                        jobDoneMap.clear();
                        docIdMap.clear();

                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            String docId = doc.getId();
                            String date = doc.getString("date");
                            String jobDesc = doc.getString("job_describe");
                            String jobStatus = doc.getString("job_status");

                            String dateKey = convertDateToDisplayFormat(date);
                            docIdMap.put(dateKey, docId);
                            jobMap.put(dateKey, jobDesc);
                            jobDoneMap.put(dateKey, "done".equals(jobStatus));
                        }
                    } else {
                        Toast.makeText(getContext(), "Failed to read from Firestore", Toast.LENGTH_SHORT).show();
                    }
                    if (onFinish != null) onFinish.run();
                });
    }

    /** 添加/更新某个日期的任务到 Firestore，同时写入 usersID */
    private void addOrUpdateJobInFirebase(String dateKey, String jobDesc, boolean done) {
        String dateIso = convertDateToIsoFormat(dateKey);
        String existingDocId = docIdMap.get(dateKey);
        String jobStatus = done ? "done" : "not done";

        // 如果已有 docId，说明这个日期在 docIdMap 中，就直接拿这个 docId 来构造 docRef
        DocumentReference docRef;
        if (existingDocId != null) {
            docRef = jobsRef.document(existingDocId);
        } else {
            // 否则才创建一个新的 docRef
            docRef = jobsRef.document();
        }

        String docId = docRef.getId();

        Map<String, Object> data = new HashMap<>();
        data.put("CropPlanJobsID", docId);
        data.put("date", dateIso);
        data.put("job_describe", jobDesc);
        data.put("job_status", jobStatus);
        data.put("usersID", getCurrentUsersID());

        docRef.set(data)
                .addOnSuccessListener(aVoid -> {
                    if (existingDocId != null) {
                        Toast.makeText(getContext(), "Task updated in Firestore", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Task added to Firestore", Toast.LENGTH_SHORT).show();
                        docIdMap.put(dateKey, docId);
                    }

                    ((MainActivity) getActivity()).syncJobToNotification(docId);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Failed to add/update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    /** 删除某个日期的任务 */
    private void removeJobInFirebase(String dateKey) {
        String existingDocId = docIdMap.get(dateKey);
        if (existingDocId != null) {
            jobsRef.document(existingDocId).delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(getContext(), "Task removed from Firestore", Toast.LENGTH_SHORT).show();

                        String isoDate = convertDateToIsoFormat(dateKey);
                        String removedMessage = "Your plan on " + dateKey + " has been removed.";

                        ((MainActivity) getActivity()).addNotification(
                                "",
                                removedMessage, // jobDescribe
                                isoDate,
                                "removed"     // n_job_status
                        );
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(getContext(), "Failed to remove: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    // --------------------- 下面是你的原逻辑：日历生成、UI显示等 --------------------

    private boolean isPointInsideView(float x, float y, View view) {
        if (view == null) return false;
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        float viewX = location[0];
        float viewY = location[1];
        float viewWidth = view.getWidth();
        float viewHeight = view.getHeight();
        return (x >= viewX && x <= (viewX + viewWidth) &&
                y >= viewY && y <= (viewY + viewHeight));
    }

    private void updateMonthLabel(TextView monthLabel) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        monthLabel.setText(sdf.format(calendarInstance.getTime()));
    }

    private void generateCalendar(GridLayout calendar, final LinearLayout jobContainer) {
        calendar.removeAllViews();
        calendar.setColumnCount(7);

        String[] weekDays = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String day : weekDays) {
            TextView weekDay = new TextView(getContext());
            weekDay.setText(day);
            weekDay.setGravity(Gravity.CENTER);
            weekDay.setTextColor(Color.BLACK);
            weekDay.setTextSize(18);
            weekDay.setTypeface(null, Typeface.BOLD);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = GridLayout.LayoutParams.WRAP_CONTENT;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(40, 60, 43, 50);
            weekDay.setLayoutParams(params);
            calendar.addView(weekDay);
        }

        Calendar specificCalendar = (Calendar) calendarInstance.clone();
        specificCalendar.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = specificCalendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int firstDayOfWeek = specificCalendar.get(Calendar.DAY_OF_WEEK) - 1;

        for (int i = 0; i < firstDayOfWeek; i++) {
            TextView empty = new TextView(getContext());
            empty.setText("");
            calendar.addView(empty);
        }

        for (int day = 1; day <= daysInMonth; day++) {
            View dateItem = LayoutInflater.from(getContext()).inflate(R.layout.calendar_date_item, calendar, false);

            int cellSize = dpToPx(50);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = cellSize;
            params.height = cellSize;
            params.setMargins(dpToPx(5), dpToPx(5), dpToPx(5), dpToPx(5));
            dateItem.setLayoutParams(params);

            TextView dateText = dateItem.findViewById(R.id.date_text);
            ImageView marker = dateItem.findViewById(R.id.marker);
            dateText.setText(String.valueOf(day));

            final int finalDay = day;
            Calendar tempCal = (Calendar) calendarInstance.clone();
            tempCal.set(Calendar.DAY_OF_MONTH, finalDay);
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
            SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
            String formattedDate = dateFormat.format(tempCal.getTime());
            String dayOfWeek = dayFormat.format(tempCal.getTime());
            final String dateKey = formattedDate + " " + dayOfWeek;

            if (jobMap.containsKey(dateKey)) {
                marker.setVisibility(View.VISIBLE);

                Boolean done = jobDoneMap.get(dateKey);
                if (done != null && done) {
                    marker.setImageResource(R.drawable.light_green_circle);

                    // ====== 给已完成的日期设置长按事件(删除) ======
                    dateItem.setOnLongClickListener(v -> {
                        // 弹出对话框询问是否删除
                        new AlertDialog.Builder(getContext())
                                .setIcon(android.R.drawable.ic_dialog_alert)
                                .setTitle("Remove Completed Job?")
                                .setMessage("Do you want to delete the completed job for " + dateKey + "?")
                                .setPositiveButton("Yes", (dialog, which) -> {
                                    jobMap.remove(dateKey);
                                    jobDoneMap.remove(dateKey);

                                    // 从 Firebase 删除文档
                                    removeJobInFirebase(dateKey);

                                    // 刷新日历
                                    generateCalendar((GridLayout) getView().findViewById(R.id.calendar),
                                            (LinearLayout) getView().findViewById(R.id.job_container));

                                    // 关闭 BottomSheet（若当前正显示 "calendar_done_job.xml"）
                                    bottomSheetBehavior.setHideable(true);
                                    bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);

                                    Toast.makeText(getContext(),
                                            "Removed the completed task for " + dateKey,
                                            Toast.LENGTH_SHORT).show();
                                })
                                .setNegativeButton("No", null)
                                .show();

                        return true; // 表示已处理长按事件
                    });

                } else {
                    marker.setImageResource(R.drawable.light_yellow_circle);
                }

                dateItem.setOnClickListener(v -> {
                    Toast.makeText(getContext(), "Selected date: " + finalDay, Toast.LENGTH_SHORT).show();
                    currentDateText = dateKey;
                    currentJobText = jobMap.get(dateKey);

                    if (done != null && done) {
                        showDoneJobLayout();
                    } else {
                        showCheckJobLayout();
                    }
                });
            } else {
                marker.setVisibility(View.GONE);
                dateItem.setOnClickListener(v -> {
                    Toast.makeText(getContext(), "Selected date: " + finalDay, Toast.LENGTH_SHORT).show();
                    currentDateText = dateKey;
                    currentJobText = "";
                    showAddJobLayout();
                });
            }
            calendar.addView(dateItem);
        }
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }

    private int getAvailableHeight() {
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int usedHeight = 0;
        View titleBar = getView().findViewById(R.id.title_bar);
        View monthNav = getView().findViewById(R.id.month_navigation);
        View calendarView = getView().findViewById(R.id.calendar);
        if (titleBar != null) {
            usedHeight += titleBar.getHeight();
        }
        if (monthNav != null) {
            usedHeight += monthNav.getHeight();
        }
        if (calendarView != null) {
            usedHeight += calendarView.getHeight();
        }
        return screenHeight - usedHeight;
    }

    private void showMonthYearPicker(TextView monthLabel, GridLayout calendar) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = getLayoutInflater().inflate(R.layout.activity_month_year_picker, null);
        NumberPicker yearPicker = view.findViewById(R.id.year_picker);
        NumberPicker monthPicker = view.findViewById(R.id.month_picker);

        yearPicker.setMinValue(2000);
        yearPicker.setMaxValue(2099);
        yearPicker.setValue(calendarInstance.get(Calendar.YEAR));

        String[] months = getResources().getStringArray(R.array.months);
        monthPicker.setDisplayedValues(months);
        monthPicker.setMinValue(0);
        monthPicker.setMaxValue(11);
        monthPicker.setValue(calendarInstance.get(Calendar.MONTH));

        builder.setView(view);
        builder.setPositiveButton("OK", (dialog, which) -> {
            int selectedYear = yearPicker.getValue();
            int selectedMonth = monthPicker.getValue();
            calendarInstance.set(Calendar.YEAR, selectedYear);
            calendarInstance.set(Calendar.MONTH, selectedMonth);
            updateMonthLabel(monthLabel);
            generateCalendar(calendar, jobContainer);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void handleCancelInAddingJob() {
        if (previousMode == PlaningCalendar.BottomSheetMode.ADD_JOB) {
            showAddJobLayout();
        } else if (previousMode == PlaningCalendar.BottomSheetMode.CHECK_JOB) {
            showCheckJobLayout();
        } else {
            bottomSheetBehavior.setHideable(true);
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        }
    }


    private String formatJobTextWithDash(String rawText) {
        if (rawText == null || rawText.isEmpty()) {
            return "";
        }
        // 按换行符拆分
        String[] lines = rawText.split("\\r?\\n");
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append("- ").append(line).append("\n");
        }
        // 去掉末尾多余的换行
        return sb.toString().trim();
    }

    private void showAddJobLayout() {
        currentMode = PlaningCalendar.BottomSheetMode.ADD_JOB;
        jobContainer.removeAllViews();

        View addJobView = LayoutInflater.from(getContext())
                .inflate(R.layout.calendar_add_job, jobContainer, false);

        TextView dateLabel = addJobView.findViewById(R.id.date_label);
        dateLabel.setText(currentDateText);

        addJobView.findViewById(R.id.add_icon_background).setOnClickListener(v -> {
            showAddingJobLayout(PlaningCalendar.BottomSheetMode.ADD_JOB);
        });

        addJobView.findViewById(R.id.A_continue_btn).setOnClickListener(v -> {
            bottomSheetBehavior.setHideable(true);
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        });

        jobContainer.addView(addJobView);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showAddingJobLayout(PlaningCalendar.BottomSheetMode fromMode) {
        previousMode = fromMode;
        currentMode = PlaningCalendar.BottomSheetMode.ADDING_JOB;
        jobContainer.removeAllViews();

        View addingView = LayoutInflater.from(getContext())
                .inflate(R.layout.calendar_adding_job, jobContainer, false);

        EditText jobInput = addingView.findViewById(R.id.job_input);
        String rawText = currentJobText.startsWith("- ") ? currentJobText.substring(2) : currentJobText;
        jobInput.setText(rawText);

        TextView dateLabel = addingView.findViewById(R.id.date_label);
        TextView noticeLabel = addingView.findViewById(R.id.notice_date_label);
        dateLabel.setText(currentDateText);
        noticeLabel.setText(currentDateText);

        // 点击 "Add" 按钮
        addingView.findViewById(R.id.add_btn).setOnClickListener(v -> {
            String inputText = jobInput.getText().toString().trim();
            if (inputText.isEmpty()) {
                Toast.makeText(getContext(), "Please enter your required job details before adding.", Toast.LENGTH_SHORT).show();
                return;
            }
            currentJobText = inputText;
            jobMap.put(currentDateText, currentJobText);

            // 这里 job_status = "not done"
            addOrUpdateJobInFirebase(currentDateText, currentJobText, false);

            String isoDate = convertDateToIsoFormat(currentDateText);


            generateCalendar((GridLayout) getView().findViewById(R.id.calendar), jobContainer);
            showCheckJobLayout();
        });

        addingView.findViewById(R.id.A_cancel_btn).setOnClickListener(v -> {
            handleCancelInAddingJob();
        });

        jobContainer.addView(addingView);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showCheckJobLayout() {
        currentMode = PlaningCalendar.BottomSheetMode.CHECK_JOB;
        jobContainer.removeAllViews();

        View checkView = LayoutInflater.from(getContext())
                .inflate(R.layout.calendar_check_job, jobContainer, false);

        String displayText = formatJobTextWithDash(currentJobText);

        TextView jobDescribeLabel = checkView.findViewById(R.id.job_describe_label);
        jobDescribeLabel.setText(displayText);


        TextView dateLabel = checkView.findViewById(R.id.date_label);
        dateLabel.setText(currentDateText);

        checkView.findViewById(R.id.edit_btn).setOnClickListener(v -> {
            showAddingJobLayout(PlaningCalendar.BottomSheetMode.CHECK_JOB);
        });

        ImageView doneIconBg = checkView.findViewById(R.id.done_icon_background);
        doneIconBg.setOnClickListener(v -> {
            showEditJobLayout();
        });

        ImageView removeIconBg = checkView.findViewById(R.id.remove_icon_background);
        removeIconBg.setOnClickListener(v -> {
            showRemoveJobLayout();
        });

        checkView.findViewById(R.id.C_continue_btn).setOnClickListener(v -> {
            bottomSheetBehavior.setHideable(true);
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        });

        jobContainer.addView(checkView);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showEditJobLayout() {
        currentMode = PlaningCalendar.BottomSheetMode.EDIT_JOB;
        jobContainer.removeAllViews();

        View editView = LayoutInflater.from(getContext())
                .inflate(R.layout.calendar_edit_job, jobContainer, false);

        String displayText = formatJobTextWithDash(currentJobText);

        TextView jobLabel = editView.findViewById(R.id.job_describe_label);
        jobLabel.setText(displayText);


        TextView dateLabel = editView.findViewById(R.id.date_label);
        dateLabel.setText(currentDateText);

        View doneBtn = editView.findViewById(R.id.done_btn);
        doneBtn.setOnClickListener(v -> {
            jobDoneMap.put(currentDateText, true);
            addOrUpdateJobInFirebase(currentDateText, currentJobText, true);

            generateCalendar((GridLayout) getView().findViewById(R.id.calendar), (LinearLayout) getView().findViewById(R.id.job_container));
            showDoneJobLayout();
        });

        editView.findViewById(R.id.E_cancel_btn).setOnClickListener(v -> {
            showCheckJobLayout();
        });

        jobContainer.addView(editView);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showDoneJobLayout() {
        currentMode = PlaningCalendar.BottomSheetMode.DONE_JOB;
        jobContainer.removeAllViews();

        View doneView = LayoutInflater.from(getContext())
                .inflate(R.layout.calendar_done_job, jobContainer, false);

        String displayText = formatJobTextWithDash(currentJobText);

        TextView jobLabel = doneView.findViewById(R.id.job_describe_label);
        jobLabel.setText(displayText);

        TextView dateLabel = doneView.findViewById(R.id.date_label);
        dateLabel.setText(currentDateText);

        doneView.findViewById(R.id.D_continue_btn).setOnClickListener(v -> {
            bottomSheetBehavior.setHideable(true);
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        });

        jobContainer.addView(doneView);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void showRemoveJobLayout() {
        currentMode = PlaningCalendar.BottomSheetMode.REMOVE_JOB;
        jobContainer.removeAllViews();

        View removeView = LayoutInflater.from(getContext())
                .inflate(R.layout.calendar_remove_job, jobContainer, false);

        String displayText = formatJobTextWithDash(currentJobText);

        TextView jobLabel = removeView.findViewById(R.id.job_describe_label);
        jobLabel.setText(displayText);

        TextView dateLabel = removeView.findViewById(R.id.date_label);
        dateLabel.setText(currentDateText);

        removeView.findViewById(R.id.yes_btn).setOnClickListener(v -> {
            jobMap.remove(currentDateText);
            currentJobText = "";

            removeJobInFirebase(currentDateText);

            generateCalendar((GridLayout) getView().findViewById(R.id.calendar), (LinearLayout) getView().findViewById(R.id.job_container));
            bottomSheetBehavior.setHideable(true);
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        });

        removeView.findViewById(R.id.no_btn).setOnClickListener(v -> {
            showCheckJobLayout();
        });

        jobContainer.addView(removeView);
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    // 将 dateKey => "2025-02-14"
    private String convertDateToIsoFormat(String dateKey) {
        try {
            String[] parts = dateKey.split(" ");
            if (parts.length < 3) return "1970-01-01";
            String dayStr = parts[0];
            String monthStr = parts[1];
            String yearStr = parts[2];

            int day = Integer.parseInt(dayStr);
            int month = monthNameToInt(monthStr);
            int year = Integer.parseInt(yearStr);

            return String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day);
        } catch (Exception e) {
            e.printStackTrace();
            return "1970-01-01";
        }
    }

    // 将 "2025-02-14" => "14 February 2025 Friday"
    private String convertDateToDisplayFormat(String isoDate) {
        try {
            String[] parts = isoDate.split("-");
            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);
            int day = Integer.parseInt(parts[2]);

            Calendar cal = Calendar.getInstance();
            cal.set(year, month - 1, day);

            SimpleDateFormat df1 = new SimpleDateFormat("dd MMMM yyyy EEEE", Locale.getDefault());
            return df1.format(cal.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            return isoDate;
        }
    }

    private int monthNameToInt(String monthName) {
        monthName = monthName.toLowerCase();
        switch (monthName) {
            case "january":   return 1;
            case "february":  return 2;
            case "march":     return 3;
            case "april":     return 4;
            case "may":       return 5;
            case "june":      return 6;
            case "july":      return 7;
            case "august":    return 8;
            case "september": return 9;
            case "october":   return 10;
            case "november":  return 11;
            case "december":  return 12;
        }
        return 1;
    }

}